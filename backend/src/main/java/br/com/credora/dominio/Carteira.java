package br.com.credora.dominio;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.List;
public final class Carteira {
 private Carteira(){}
 public record Cliente(String id,String nome,String email,String telefone){}
 public record Parcela(String id,int numero,LocalDate vencimento,BigDecimal valor,BigDecimal pago){
  public BigDecimal saldo(){return valor.subtract(pago);}
  public String situacao(LocalDate hoje){return RegraCredito.situacao(valor,pago,vencimento,hoje);}
 }
 public record Operacao(String id,String clienteId,String clienteNome,LocalDate data,BigDecimal principal,BigDecimal taxaTotal,List<Parcela> parcelas){
  public BigDecimal total(){return parcelas.stream().map(Parcela::valor).reduce(BigDecimal.ZERO,BigDecimal::add);}
 }
 public record Pagamento(String id,String parcelaId,BigDecimal valor,Instant data,String forma,String responsavel){}
 public record Evento(String id,String tipo,String agregadoId,Instant data){}
 public record Resumo(long clientes,long operacoes,BigDecimal principal,BigDecimal contratado,BigDecimal recebido,BigDecimal vencido) implements java.io.Serializable {
  public BigDecimal getSaldo(){return contratado.subtract(recebido);}
 }
}
