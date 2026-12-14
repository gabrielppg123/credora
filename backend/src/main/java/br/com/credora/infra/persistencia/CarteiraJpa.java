package br.com.credora.infra.persistencia;
import br.com.credora.aplicacao.PortaCarteira;
import br.com.credora.dominio.Carteira.*;
import jakarta.persistence.*;
import jakarta.persistence.criteria.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Repository;
@Repository
public class CarteiraJpa implements PortaCarteira {
 @PersistenceContext EntityManager em;
 private Cliente map(ClienteJpa c){return new Cliente(c.id,c.nome,c.email,c.telefone);}
 private Parcela map(ParcelaJpa p){return new Parcela(p.id,p.numero,p.vencimento,p.valor,p.pago);}
 private Operacao map(OperacaoJpa o){return new Operacao(o.id,o.cliente.id,o.cliente.nome,o.data,o.principal,o.taxaTotal,o.parcelas.stream().map(this::map).toList());}
 private Pagamento map(PagamentoJpa p){return new Pagamento(p.id,p.parcela.id,p.valor,p.data,p.forma,p.responsavel);}
 @Override public List<Cliente> clientes(String busca){String termo="%"+(busca==null?"":busca.toLowerCase(Locale.ROOT))+"%";return em.createQuery("select c from ClienteJpa c where lower(c.nome) like :termo or lower(c.email) like :termo order by c.nome",ClienteJpa.class).setParameter("termo",termo).getResultList().stream().map(this::map).toList();}
 @Override public Optional<Cliente> cliente(String id){return Optional.ofNullable(em.find(ClienteJpa.class,id)).map(this::map);}
 @Override public void salvarCliente(Cliente c){ClienteJpa e=em.find(ClienteJpa.class,c.id());boolean novo=e==null;if(novo){e=new ClienteJpa();e.id=c.id();}e.nome=c.nome();e.email=c.email();e.telefone=c.telefone();if(novo)em.persist(e);}
 @Override public List<Operacao> operacoes(String clienteId){
  String jpql="select distinct o from OperacaoJpa o join fetch o.cliente left join fetch o.parcelas"+(clienteId==null||clienteId.isBlank()?"":" where o.cliente.id=:cliente")+" order by o.data desc,o.id";
  var q=em.createQuery(jpql,OperacaoJpa.class);if(clienteId!=null&&!clienteId.isBlank())q.setParameter("cliente",clienteId);return q.getResultList().stream().map(this::map).toList();
 }
 @Override public Optional<Operacao> operacao(String id){return em.createQuery("select distinct o from OperacaoJpa o join fetch o.cliente left join fetch o.parcelas where o.id=:id",OperacaoJpa.class).setParameter("id",id).getResultList().stream().findFirst().map(this::map);}
 @Override public void salvarOperacao(Operacao o){OperacaoJpa e=new OperacaoJpa();e.id=o.id();e.cliente=em.getReference(ClienteJpa.class,o.clienteId());e.data=o.data();e.principal=o.principal();e.taxaTotal=o.taxaTotal();for(Parcela p:o.parcelas()){ParcelaJpa x=new ParcelaJpa();x.id=p.id();x.operacao=e;x.numero=p.numero();x.vencimento=p.vencimento();x.valor=p.valor();x.pago=p.pago();e.parcelas.add(x);}em.persist(e);}
 @Override public Optional<Parcela> bloquearParcela(String id){return Optional.ofNullable(em.find(ParcelaJpa.class,id,LockModeType.PESSIMISTIC_WRITE)).map(this::map);}
 @Override public void registrarPagamento(Pagamento p,BigDecimal novoPago){ParcelaJpa parcela=em.find(ParcelaJpa.class,p.parcelaId());parcela.pago=novoPago;PagamentoJpa e=new PagamentoJpa();e.id=p.id();e.parcela=parcela;e.valor=p.valor();e.data=p.data();e.forma=p.forma();e.responsavel=p.responsavel();em.persist(e);}
 @Override public List<Pagamento> pagamentos(String id){return em.createQuery("select p from PagamentoJpa p join fetch p.parcela where p.parcela.id=:id order by p.data desc",PagamentoJpa.class).setParameter("id",id).getResultList().stream().map(this::map).toList();}
 // Criteria API: predicados opcionais, tipos explícitos e parâmetros gerenciados pelo Hibernate.
 @Override public List<ParcelaComOperacao> recebiveis(LocalDate de,LocalDate ate,String clienteId,boolean abertas){
  CriteriaBuilder cb=em.getCriteriaBuilder();CriteriaQuery<ParcelaJpa> cq=cb.createQuery(ParcelaJpa.class);Root<ParcelaJpa> p=cq.from(ParcelaJpa.class);p.fetch("operacao").fetch("cliente");List<Predicate> filtros=new ArrayList<>();
  if(de!=null)filtros.add(cb.greaterThanOrEqualTo(p.<LocalDate>get("vencimento"),de));if(ate!=null)filtros.add(cb.lessThanOrEqualTo(p.<LocalDate>get("vencimento"),ate));if(clienteId!=null&&!clienteId.isBlank())filtros.add(cb.equal(p.get("operacao").get("cliente").get("id"),clienteId));if(abertas)filtros.add(cb.greaterThan(p.<BigDecimal>get("valor"),p.<BigDecimal>get("pago")));
  cq.select(p).where(filtros.toArray(Predicate[]::new)).orderBy(cb.asc(p.get("vencimento")),cb.asc(p.get("id")));return em.createQuery(cq).getResultList().stream().map(x->new ParcelaComOperacao(map(x),x.operacao.id,x.operacao.cliente.nome)).toList();
 }
 private BigDecimal zero(BigDecimal b){return b==null?BigDecimal.ZERO:b;}
 @Override public Resumo resumo(LocalDate hoje){
  long clientes=em.createQuery("select count(c) from ClienteJpa c",Long.class).getSingleResult();long operacoes=em.createQuery("select count(o) from OperacaoJpa o",Long.class).getSingleResult();
  BigDecimal principal=zero(em.createQuery("select sum(o.principal) from OperacaoJpa o",BigDecimal.class).getSingleResult());
  BigDecimal total=zero(em.createQuery("select sum(p.valor) from ParcelaJpa p",BigDecimal.class).getSingleResult());
  BigDecimal recebido=zero(em.createQuery("select sum(p.pago) from ParcelaJpa p",BigDecimal.class).getSingleResult());
  BigDecimal vencido=zero(em.createQuery("select sum(p.valor-p.pago) from ParcelaJpa p where p.vencimento<:hoje and p.pago<p.valor",BigDecimal.class).setParameter("hoje",hoje).getSingleResult());return new Resumo(clientes,operacoes,principal,total,recebido,vencido);
 }
 @Override public void registrarEvento(Evento e){EventoJpa x=new EventoJpa();x.id=e.id();x.tipo=e.tipo();x.agregadoId=e.agregadoId();x.data=e.data();x.publicado=false;em.persist(x);}
}
