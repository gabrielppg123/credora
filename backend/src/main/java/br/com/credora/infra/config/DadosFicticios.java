package br.com.credora.infra.config;
import br.com.credora.aplicacao.PortaCarteira;
import br.com.credora.dominio.Carteira.*;
import br.com.credora.dominio.RegraCredito;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
@Component
@ConditionalOnProperty(name="credora.seed",havingValue="true")
public class DadosFicticios implements CommandLineRunner {
 private final PortaCarteira porta;
 public DadosFicticios(PortaCarteira porta){this.porta=porta;}
 private String id(){return UUID.randomUUID().toString();}
 @Override @Transactional public void run(String... args){
  if(!porta.clientes("").isEmpty())return;
  String[] nomes={"Aurora Comércio Digital","Mariana Alves Ribeiro","Vértice Serviços","Felipe Costa Martins","Lúcia Andrade Nunes","Horizonte Tecnologia","Rafael Souza Lima","Camila Rocha Santos"};
  LocalDate hoje=LocalDate.now();
  for(int i=0;i<nomes.length;i++){
   var c=new Cliente(id(),nomes[i],"cliente"+(i+1)+"@example.test","");porta.salvarCliente(c);
   BigDecimal principal=BigDecimal.valueOf(4000L+i*1750L).setScale(2);BigDecimal taxa=new BigDecimal("6.00");var valores=RegraCredito.parcelar(principal,taxa,6);
   List<Parcela> parcelas=new ArrayList<>();LocalDate inicio=hoje.minusMonths(i%4+1);
   for(int n=0;n<6;n++)parcelas.add(new Parcela(id(),n+1,inicio.plusMonths(n),valores.get(n),new BigDecimal("0.00")));
   var op=new Operacao(id(),c.id(),c.nome(),inicio.minusDays(10),principal,taxa,parcelas);porta.salvarOperacao(op);
   porta.registrarEvento(new Evento(id(),"CREDITO_CONTRATADO",op.id(),Instant.now()));
   for(int n=0;n<Math.min(2,i%3);n++){
    var p=parcelas.get(n);if(p.vencimento().isAfter(hoje))continue;
    BigDecimal valor=n==1?p.valor().divide(BigDecimal.valueOf(2),2,java.math.RoundingMode.DOWN):p.valor();
    var pag=new Pagamento(id(),p.id(),valor,p.vencimento().atStartOfDay(ZoneId.systemDefault()).toInstant(),"PIX","carga-inicial");porta.registrarPagamento(pag,valor);porta.registrarEvento(new Evento(id(),"PAGAMENTO_REGISTRADO",pag.id(),Instant.now()));
   }
  }
 }
}
