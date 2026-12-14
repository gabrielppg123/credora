package br.com.credora.infra.persistencia;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Entity @Table(name="parcelas",uniqueConstraints=@UniqueConstraint(columnNames={"operacao_id","numero"}),indexes=@Index(name="ix_parcela_vencimento",columnList="vencimento"))
public class ParcelaJpa {
 @Id @Column(length=36) String id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="operacao_id") OperacaoJpa operacao;
 @Column(nullable=false) int numero;
 @Column(nullable=false) LocalDate vencimento;
 @Column(nullable=false,precision=19,scale=2) BigDecimal valor;
 @Column(nullable=false,precision=19,scale=2) BigDecimal pago;
 @Version long versao;
 protected ParcelaJpa(){}
}
