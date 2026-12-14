package br.com.credora.infra.persistencia;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
@Entity @Table(name="pagamentos")
public class PagamentoJpa {
 @Id @Column(length=36) String id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="parcela_id") ParcelaJpa parcela;
 @Column(nullable=false,precision=19,scale=2) BigDecimal valor;
 @Column(nullable=false) Instant data;
 @Column(nullable=false,length=30) String forma;
 @Column(nullable=false,length=100) String responsavel;
 protected PagamentoJpa(){}
}
