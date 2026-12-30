package com.phandabiz.phandabiz_api.notification;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Security;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.http.HttpResponse;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.phandabiz.phandabiz_api.common.ResourceNotFoundException;
import com.phandabiz.phandabiz_api.order.NewOrderEvent;
import com.phandabiz.phandabiz_api.user.User;
import com.phandabiz.phandabiz_api.user.UserRepository;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import tools.jackson.databind.ObjectMapper;

@Service
@Slf4j
public class WebPushService {

    @Value("${webpush.vapid.public-key:}")
    private String publicKey;

    @Value("${webpush.vapid.private-key:}")
    private String privateKey;

    @Value("${webpush.vapid.subject:mailto:contato@seudominio.com}")
    private String subject;

    @Autowired
    private PushSubscriptionRepository subscriptionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private PushService pushService;

    @PostConstruct
    void init() {
        if (publicKey == null || publicKey.isBlank() || privateKey == null || privateKey.isBlank()) {
            log.warn("Chaves VAPID não configuradas; notificações Web Push desativadas.");
            return;
        }
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
        try {
            this.pushService = new PushService(publicKey, privateKey, subject);
        } catch (GeneralSecurityException e) {
            log.error("Falha ao inicializar PushService VAPID: {}", e.getMessage(), e);
        }
    }

    public String getPublicKey() {
        return publicKey;
    }

    @Transactional
    public void subscribe(UUID userId, PushDtos.SubscribeRequest req) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Utilizador não encontrado."));

        // Se o mesmo telemóvel/browser trocar de conta, reatribui o endpoint ao novo utilizador
        PushSubscription sub = subscriptionRepository.findByEndpoint(req.endpoint())
            .orElseGet(PushSubscription::new);

        sub.setUser(user);
        sub.setEndpoint(req.endpoint());
        sub.setP256dh(req.keys().p256dh());
        sub.setAuth(req.keys().auth());
        subscriptionRepository.save(sub);
    }

    @Transactional
    public void unsubscribe(UUID userId, String endpoint) {
        subscriptionRepository.deleteByEndpointAndUserId(endpoint, userId);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onNewOrder(NewOrderEvent event) {
        if (pushService == null) {
            return;
        }

        List<PushSubscription> subscriptions =
            subscriptionRepository.findByUserId(event.merchantUserId());
        if (subscriptions.isEmpty()) {
            return;
        }

        String payloadJson;
        try {
            payloadJson = objectMapper.writeValueAsString(Map.of(
                "title", "Novo pedido no PhandaBiz!",
                "body", event.quantity() + "x " + event.productName()
                    + " — " + event.total() + " " + event.currency(),
                "url", "/dashboard/orders"
            ));
        } catch (Exception e) {
            log.error("Falha ao serializar payload push do pedido {}: {}", event.orderId(), e.getMessage());
            return;
        }

        byte[] payloadBytes = payloadJson.getBytes(StandardCharsets.UTF_8);

        for (PushSubscription sub : subscriptions) {
            try {
                Notification notification = new Notification(
                    sub.getEndpoint(),
                    sub.getP256dh(),
                    sub.getAuth(),
                    payloadBytes
                );
                HttpResponse response = pushService.send(notification);
                int status = response.getStatusLine().getStatusCode();

                // Subscrição expirada ou revogada pelo utilizador -> limpar da BD
                if (status == 404 || status == 410) {
                    subscriptionRepository.deleteById(sub.getId());
                } else if (status >= 400) {
                    log.warn("Push devolveu HTTP {} para endpoint {}", status, sub.getEndpoint());
                }
            } catch (Exception e) {
                log.warn("Erro ao enviar push para {}: {}", sub.getEndpoint(), e.getMessage());
            }
        }
    }
}
