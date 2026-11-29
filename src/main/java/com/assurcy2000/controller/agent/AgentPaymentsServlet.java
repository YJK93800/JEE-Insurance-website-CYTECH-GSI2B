package com.assurcy2000.controller.agent;

import com.assurcy2000.controller.BaseServlet;
import com.assurcy2000.dto.PaymentFilter;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.model.Payment;
import com.assurcy2000.model.enums.PaymentMethod;
import com.assurcy2000.security.Permission;
import com.assurcy2000.security.Policy;
import com.assurcy2000.security.UserSession;
import com.assurcy2000.service.PaymentService;
import com.assurcy2000.service.exceptions.NotFoundException;
import com.assurcy2000.service.exceptions.ValidationException;
import com.assurcy2000.util.Validation;
import com.assurcy2000.util.Formats;
import com.assurcy2000.util.RequestParams;
import com.assurcy2000.util.Views;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Paiements de tous les clients.
 * <ul>
 *   <li>{@code GET  /agent/payments[?filter=paid|pending|due][&q=…][&contractId=12][&pay=ID]} :
 *       liste avec onglets et recherche ; {@code pay=ID} pré-sélectionne une échéance dans le formulaire ;</li>
 *   <li>{@code POST /agent/payments} avec {@code paymentId}, {@code paymentMethod}, {@code paymentDate} :
 *       l'échéance devient {@code EFFECTUE} ;</li>
 *   <li>{@code GET  /admin/payments[…]} : admin, mêmes listes en consultation seule (pas de formulaire).</li>
 * </ul>
 */
@WebServlet({"/agent/payments", "/admin/payments"})
public class AgentPaymentsServlet extends BaseServlet {

    /** Service métier des paiements. */
    private final PaymentService paymentService = new PaymentService();

    /**
     * Affiche la liste des paiements (voir {@link #show}).
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        show(req, resp, user(req));
    }

    /**
     * Enregistre le paiement d'une échéance.
     * <p>
     * La servlet vérifie les saisies (échéance, mode et date de paiement), puis le
     * service vérifie que l'échéance n'est ni payée ni annulée et que la date n'est pas
     * dans le futur. En cas de succès, redirection vers l'onglet des paiements effectués ;
     * sinon, la page est réaffichée en 400 avec les erreurs.
     *
     * @param req  requête HTTP (champs {@code paymentId}, {@code paymentMethod}, {@code paymentDate})
     * @param resp réponse HTTP
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = user(req);

        // 1. Vérification des saisies par la servlet
        Map<String, String> errors = new LinkedHashMap<>();
        Long paymentId = Validation.requiredId(RequestParams.get(req, "paymentId"), "paymentId",
                "Choisissez l'échéance à encaisser.", errors);
        PaymentMethod method = RequestParams.optionalEnum(req, "paymentMethod", PaymentMethod.class);
        if (method == null) errors.put("paymentMethod", "Choisissez le mode de paiement.");
        LocalDate date = Validation.requiredDate(RequestParams.get(req, "paymentDate"), "paymentDate",
                "La date de paiement", errors);

        // 2. Le service vérifie l'échéance (ni payée ni annulée) et la date (pas dans le futur)
        if (errors.isEmpty()) {
            try {
                Payment p = paymentService.markPaid(user, paymentId, method, date);
                UserSession.success(req, "Paiement de l'échéance du " + Formats.date(p.getDueDate()) + " enregistré pour "
                        + p.getContract().getNumber() + ".");
                redirect(req, resp, "/agent/payments?filter=paid");
                return;
            } catch (ValidationException e) {
                errors.putAll(e.getErrors());
            }
        }
        rejectForm(req, resp, errors);
        show(req, resp, user);
    }

    /**
     * Prépare et affiche la page des paiements.
     * <p>
     * La liste est filtrée par onglet ({@code filter}), recherche ({@code q}) et contrat
     * ({@code contractId}) ; le résumé est calculé sur tous les paiements visibles.
     * Si l'utilisateur a la permission {@link Permission#PAYMENT_WRITE} (agent), le formulaire
     * d'encaissement est préparé : échéances à payer, échéance pré-sélectionnée (celle du POST
     * en erreur, sinon {@code ?pay=ID}) et modes de paiement. Les erreurs éventuelles ont déjà
     * été posées par {@code rejectForm}.
     *
     * @param req  requête HTTP
     * @param resp réponse HTTP
     * @param user utilisateur connecté (agent ou administrateur)
     * @throws ServletException en cas d'erreur lors du rendu de la JSP
     * @throws IOException      en cas d'erreur d'entrée/sortie
     */
    private void show(HttpServletRequest req, HttpServletResponse resp, SessionUser user)
            throws ServletException, IOException {
        Long contractId = optionalIdParam(req, "contractId");
        PaymentFilter filter = PaymentFilter.fromParam(RequestParams.get(req, "filter"));
        String q = RequestParams.get(req, "q");

        List<Payment> all = paymentService.visible(user, contractId);
        req.setAttribute("payments", paymentService.filter(all, filter, q));
        req.setAttribute("summary", paymentService.summary(all));
        req.setAttribute("filters", PaymentFilter.values());
        req.setAttribute("filter", filter);
        req.setAttribute("contractId", contractId);
        req.setAttribute("today", paymentService.today());

        boolean canWrite = Policy.can(user, Permission.PAYMENT_WRITE);
        req.setAttribute("canWrite", canWrite);
        if (canWrite) {
            List<Payment> payable = new ArrayList<>(paymentService.payable(user));
            // Échéance pré-sélectionnée : celle du POST en erreur, sinon ?pay=ID (bouton « Encaisser » d'une ligne).
            // Toujours proposée si elle est à payer, même due dans plus d'un mois.
            Long selected = RequestParams.optionalLong(req, "paymentId");
            if (selected == null) selected = RequestParams.optionalLong(req, "pay");
            Long wanted = selected;
            if (wanted != null && payable.stream().noneMatch(p -> p.getId().equals(wanted))) {
                try {
                    Payment p = paymentService.get(user, wanted);
                    if (p.getStatus().isUnpaid()) payable.add(0, p);
                } catch (NotFoundException ignored) {
                    // id inconnu : rien à pré-sélectionner
                }
            }
            req.setAttribute("payable", payable);
            req.setAttribute("selectedPaymentId", selected);
            req.setAttribute("paymentMethods", PaymentMethod.values());
        }
        render(req, resp, Views.AGENT_PAYMENTS);
    }
}
