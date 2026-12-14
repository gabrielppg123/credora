package br.com.credora.infra.persistencia;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
@Entity @Table(name="operacoes")
public class OperacaoJpa {
 @Id @Column(length=36) String id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="cliente_id") ClienteJpa cliente;
 @Column(nullable=false) LocalDate data;
 @Column(nullable=false,precision=19,scale=2) BigDecimal principal;
 @Column(nullable=false,precision=7,scale=2) BigDecimal taxaTotal;
 @OneToMany(mappedBy="operacao",cascade=CascadeType.PERSIST,fetch=FetchType.LAZY) @OrderBy("numero ASC") List<ParcelaJpa> parcelas=new ArrayList<>();
 protected OperacaoJpa(){}
}
