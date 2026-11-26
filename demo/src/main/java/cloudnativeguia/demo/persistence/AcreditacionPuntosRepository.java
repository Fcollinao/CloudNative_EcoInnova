package cloudnativeguia.demo.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

public interface AcreditacionPuntosRepository extends JpaRepository<AcreditacionPuntos, UUID> {
    @Transactional
    @Modifying
    @Query(value = """
            insert into ecoinnova.acreditaciones_puntos
                (solicitud_id, material, peso_kilos, puntos)
            values (:solicitudId, :material, :pesoKilos, :puntos)
            on conflict (solicitud_id) do nothing
            """, nativeQuery = true)
    int insertarSiNoExiste(
            @Param("solicitudId") UUID solicitudId,
            @Param("material") String material,
            @Param("pesoKilos") BigDecimal pesoKilos,
            @Param("puntos") BigDecimal puntos);
}


