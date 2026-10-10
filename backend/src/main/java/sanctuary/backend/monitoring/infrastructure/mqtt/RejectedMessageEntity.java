package sanctuary.backend.monitoring.infrastructure.mqtt;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** un message que la surveillance n'a pas pu lire avec la raison du rejet */
@Entity
@Table(schema = "monitoring", name = "rejected_message")
class RejectedMessageEntity {

    // au-delà on tronque pour qu'un message énorme ne remplisse pas la base
    static final int MAX_PAYLOAD = 10_000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "received_at")
    private Instant receivedAt;

    private String topic;

    private String payload;

    private String reason;

    protected RejectedMessageEntity() {
        // requis par JPA
    }

    RejectedMessageEntity(String topic, String payload, String reason, Instant receivedAt) {
        this.topic = topic;
        // on retire le caractère nul que PostgreSQL refuse dans un texte
        String readable = payload == null ? "" : payload.replace("\u0000", "");
        this.payload = readable.length() > MAX_PAYLOAD ? readable.substring(0, MAX_PAYLOAD) : readable;
        this.reason = reason;
        this.receivedAt = receivedAt;
    }

    String getTopic() {
        return topic;
    }

    String getPayload() {
        return payload;
    }

    String getReason() {
        return reason;
    }
}
