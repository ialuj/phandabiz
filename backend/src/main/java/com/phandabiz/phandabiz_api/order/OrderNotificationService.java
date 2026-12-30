package com.phandabiz.phandabiz_api.order;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class OrderNotificationService {

    private static final long EMITTER_TIMEOUT_MS = 30L * 60L * 1000L; // 30 min

    private final Map<UUID, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(UUID merchantUserId) {
        SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT_MS);

        emitters
            .computeIfAbsent(merchantUserId, id -> new CopyOnWriteArrayList<>())
            .add(emitter);

        emitter.onCompletion(() -> removeEmitter(merchantUserId, emitter));
        emitter.onTimeout(() -> removeEmitter(merchantUserId, emitter));
        emitter.onError(ex -> removeEmitter(merchantUserId, emitter));

        // Envia evento inicial para abrir o stream de imediato nos proxies
        try {
            emitter.send(SseEmitter.event().name("connected").data("ok"));
        } catch (IOException | IllegalStateException e) {
            removeEmitter(merchantUserId, emitter);
        }

        return emitter;
    }

    // Só envia se o pedido for efetivamente gravado na BD
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onNewOrder(NewOrderEvent event) {
        List<SseEmitter> list = emitters.get(event.merchantUserId());
        if (list == null || list.isEmpty()) {
            return;
        }

        for (SseEmitter emitter : list) {
            try {
                emitter.send(SseEmitter.event().name("new-order").data(event));
            } catch (IOException | IllegalStateException e) {
                removeEmitter(event.merchantUserId(), emitter);
            }
        }
    }

    @Scheduled(fixedRate = 25_000)
    public void sendHeartbeat() {
        emitters.forEach((userId, list) -> {
            for (SseEmitter emitter : list) {
                try {
                    emitter.send(SseEmitter.event().comment("ping"));
                } catch (IOException | IllegalStateException e) {
                    removeEmitter(userId, emitter);
                }
            }
        });
    }

    private void removeEmitter(UUID merchantUserId, SseEmitter emitter) {
        emitters.computeIfPresent(merchantUserId, (id, list) -> {
            list.remove(emitter);
            return list.isEmpty() ? null : list;
        });
    }
}
