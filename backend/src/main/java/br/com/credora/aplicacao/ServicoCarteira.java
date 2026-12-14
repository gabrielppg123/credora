package br.com.credora.aplicacao;
import br.com.credora.dominio.Carteira.*;
import br.com.credora.dominio.RegraCredito;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
@Service
public class ServicoCarteira {
 private final PortaCarteira porta;
 public ServicoCarteira(PortaCarteira porta){this.porta=porta;}
 private String id(){return UUID.randomUUID().toString();}
 private void evento(String tipo,String id){porta.registrarEvento(new Evento(id(),tipo,id,Instant.now()));}
 @Transactional(readOnly=true) public List<Cliente> clientes(String busca){return porta.clientes(busca);}
 @Transactional @CacheEvict(cacheNames="resumo",allEntries=true)
 public Cliente salvarCliente(String id,String nome,String email,String telefone){
  if(id!=null)porta.cliente(id).orElseThrow(()->new NoSuchElementException("Cliente não encontrado."));
  if(nome==null || nome.isBlank())throw new IllegalArgumentException("Informe o nome.");
  Cliente c=new Cliente(id==null?id():id,nome.trim(),email==null?"":email.trim(),telefone==null?"":telefone.trim());porta.salvarCliente(c);return c;
 }
 @Transactional(readOnly=true) public List<Operacao> operacoes(String clienteId){return porta.operacoes(clienteId);}
 @Transactional(readOnly=true) public Operacao operacao(String id){return porta.operacao(id).orElseThrow(()->new NoSuchElementException("Operação não encontrada."));}
 @Transactional @CacheEvict(cacheNames="resumo",allEntries=true)
 public Operacao criarOperacao(String clienteId,BigDecimal principal,BigDecimal taxa,int quantidade,LocalDate primeiroVencimento){
  Cliente c=porta.cliente(clienteId).orElseThrow(()->new NoSuchElementException("Cliente não encontrado."));
  if(primeiroVencimento==null || primeiroVencimento.isBefore(LocalDate.now()))throw new IllegalArgumentException("O primeiro vencimento deve ser hoje ou futuro.");
  List<BigDecimal> valores=RegraCredito.parcelar(principal,taxa,quantidade);
  List<Parcela> parcelas=new ArrayList<>();for(int i=0;i<quantidade;i++)parcelas.add(new Parcela(id(),i+1,primeiroVencimento.plusMonths(i),valores.get(i),new BigDecimal("0.00")));
  Operacao op=new Operacao(id(),c.id(),c.nome(),LocalDate.now(),RegraCredito.dinheiro(principal),taxa,List.copyOf(parcelas));porta.salvarOperacao(op);evento("CREDITO_CONTRATADO",op.id());return op;
 }
 @Transactional @CacheEvict(cacheNames="resumo",allEntries=true)
 public Pagamento pagar(String parcelaId,BigDecimal valor,String forma,String responsavel){
  Parcela parcela=porta.bloquearParcela(parcelaId).orElseThrow(()->new NoSuchElementException("Parcela não encontrada."));
  if(forma==null || !List.of("PIX","BOLETO","TRANSFERENCIA").contains(forma))throw new IllegalArgumentException("Forma de pagamento inválida.");
  BigDecimal novoPago=RegraCredito.pagar(parcela.valor(),parcela.pago(),valor);
  Pagamento p=new Pagamento(id(),parcelaId,RegraCredito.dinheiro(valor),Instant.now(),forma,responsavel);porta.registrarPagamento(p,novoPago);evento("PAGAMENTO_REGISTRADO",p.id());return p;
 }
 @Transactional(readOnly=true) public List<Pagamento> pagamentos(String parcelaId){return porta.pagamentos(parcelaId);}
 @Transactional(readOnly=true) public List<PortaCarteira.ParcelaComOperacao> recebiveis(LocalDate de,LocalDate ate,String clienteId,boolean abertas){if(de!=null&&ate!=null&&de.isAfter(ate))throw new IllegalArgumentException("Período inválido.");return porta.recebiveis(de,ate,clienteId,abertas);}
 @Cacheable(cacheNames="resumo",key="T(java.time.LocalDate).now().toString()") @Transactional(readOnly=true)
 public Resumo resumo(){return porta.resumo(LocalDate.now());}
}
