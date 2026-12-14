package br.com.credora.infra.persistencia;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="eventos_consumidos")
public class EventoConsumidoJpa {
 @Id @Column(length=36) String id;
 @Column(nullable=false,length=40) String tipo;
 @Column(nullable=false,length=36) String agregadoId;
 @Column(nullable=false) Instant data;
 protected EventoConsumidoJpa(){}
}
