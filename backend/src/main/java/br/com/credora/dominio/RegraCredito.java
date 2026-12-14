package br.com.credora.dominio;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
public final class RegraCredito {
 private RegraCredito() {}
 public static BigDecimal dinheiro(BigDecimal valor) {
  if(valor==null) throw new IllegalArgumentException("Informe o valor.");
  try {return valor.setScale(2,RoundingMode.UNNECESSARY);} catch(ArithmeticException e){throw new IllegalArgumentException("Use no máximo duas casas decimais.");}
 }
 public static List<BigDecimal> parcelar(BigDecimal principal, BigDecimal taxaTotal, int quantidade) {
  principal=dinheiro(principal);
  if(principal.signum()<=0 || principal.compareTo(new BigDecimal("100000000"))>0 || taxaTotal==null || taxaTotal.signum()<0 || taxaTotal.compareTo(new BigDecimal("100"))>0 || quantidade<1 || quantidade>60) throw new IllegalArgumentException("Valor, taxa ou quantidade de parcelas inválidos.");
  BigDecimal total=principal.multiply(BigDecimal.ONE.add(taxaTotal.movePointLeft(2))).setScale(2,RoundingMode.HALF_UP);
  BigDecimal base=total.divide(BigDecimal.valueOf(quantidade),2,RoundingMode.DOWN);
  if(base.signum()==0) throw new IllegalArgumentException("Valor insuficiente para essa quantidade de parcelas.");
  List<BigDecimal> parcelas=new ArrayList<>();
  for(int i=1;i<=quantidade;i++) parcelas.add(i==quantidade?total.subtract(base.multiply(BigDecimal.valueOf(quantidade-1))):base);
  return List.copyOf(parcelas);
 }
 public static BigDecimal pagar(BigDecimal valorParcela, BigDecimal jaPago, BigDecimal pagamento) {
  pagamento=dinheiro(pagamento);
  if(pagamento.signum()<=0 || pagamento.compareTo(valorParcela.subtract(jaPago))>0) throw new IllegalArgumentException("Pagamento deve ser positivo e não ultrapassar o saldo da parcela.");
  return jaPago.add(pagamento);
 }
 public static String situacao(BigDecimal valor, BigDecimal pago, LocalDate vencimento, LocalDate hoje){
  if(pago.compareTo(valor)>=0)return "LIQUIDADA";
  if(vencimento.isBefore(hoje))return "VENCIDA";
  return pago.signum()>0?"PARCIAL":"ABERTA";
 }
}
