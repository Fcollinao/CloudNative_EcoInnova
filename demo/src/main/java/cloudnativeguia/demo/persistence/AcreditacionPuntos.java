package cloudnativeguia.demo.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "acreditaciones_puntos", schema = "ecoinnova")
public class AcreditacionPuntos {
    @Id
    @Column(name = "solicitud_id")
    private UUID solicitudId;

    @Column(nullable = false)
    private String material;

    @Column(name = "peso_kilos", nullable = false)
    private BigDecimal pesoKilos;

    @Column(nullable = false)
    private BigDecimal puntos;

    @Column(name = "acreditado_en", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime acreditadoEn;

    protected AcreditacionPuntos() {}
}

