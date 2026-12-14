package br.com.credora.dominio;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
class RegraCreditoTest {
 @Test void distribuiCentavosSemPerderValor(){var p=RegraCredito.parcelar(new BigDecimal("1000.00"),new BigDecimal("10"),3);assertEquals(new BigDecimal("1100.00"),p.stream().reduce(BigDecimal.ZERO,BigDecimal::add));assertEquals(new BigDecimal("366.68"),p.get(2));}
 @Test void permitePagamentoParcial(){assertEquals(new BigDecimal("70.00"),RegraCredito.pagar(new BigDecimal("100.00"),new BigDecimal("20.00"),new BigDecimal("50.00")));}
 @Test void rejeitaPagamentoAcimaDoSaldo(){assertThrows(IllegalArgumentException.class,()->RegraCredito.pagar(new BigDecimal("100.00"),new BigDecimal("80.00"),new BigDecimal("21.00")));}
 @Test void vencimentoEStatus(){assertEquals("VENCIDA",RegraCredito.situacao(new BigDecimal("100"),BigDecimal.ZERO,LocalDate.of(2026,1,1),LocalDate.of(2026,1,2)));assertEquals("LIQUIDADA",RegraCredito.situacao(new BigDecimal("100"),new BigDecimal("100"),LocalDate.of(2026,1,1),LocalDate.of(2026,1,2)));}
}
