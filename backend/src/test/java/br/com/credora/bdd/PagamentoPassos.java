package br.com.credora.bdd;
import br.com.credora.dominio.RegraCredito;
import io.cucumber.java.pt.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
public class PagamentoPassos {
 BigDecimal valor,pago;boolean rejeitado;
 @Dado("uma parcela de {int} reais com {int} reais pagos") public void parcela(int v,int p){valor=BigDecimal.valueOf(v).setScale(2);pago=BigDecimal.valueOf(p).setScale(2);}
 @Quando("registro um pagamento de {int} reais") public void pagar(int v){try{pago=RegraCredito.pagar(valor,pago,BigDecimal.valueOf(v));}catch(IllegalArgumentException e){rejeitado=true;}}
 @Então("o saldo deve ser {int} reais") public void saldo(int v){assertFalse(rejeitado);assertEquals(BigDecimal.valueOf(v).setScale(2),valor.subtract(pago));}
 @Então("o pagamento deve ser rejeitado") public void rejeitado(){assertTrue(rejeitado);}
}
