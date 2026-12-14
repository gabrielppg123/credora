package br.com.credora.infra.persistencia;
import br.com.credora.dominio.Carteira.Evento;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.*;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.NewTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Configuration
class TopicosCredora {
 @Bean NewTopic topicoCredora(){return TopicBuilder.name("credora.eventos.v1").partitions(1).replicas(1).build();}
}
@Service
public class EventosJpa {
 private static final Logger LOG=LoggerFactory.getLogger(EventosJpa.class);
 @PersistenceContext EntityManager em;
 private final KafkaTemplate<String,String> kafka;
 private final ObjectMapper mapper;
 public EventosJpa(KafkaTemplate<String,String> kafka,ObjectMapper mapper){this.kafka=kafka;this.mapper=mapper;}
 @Scheduled(fixedDelay=3000,initialDelay=5000) @Transactional
 public void publicar(){
  var pendentes=em.createQuery("select e from EventoJpa e where e.publicado=false order by e.data",EventoJpa.class).setMaxResults(10).setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
  for(var e:pendentes){try{
   var evento=new Evento(e.id,e.tipo,e.agregadoId,e.data);
   kafka.send("credora.eventos.v1",e.agregadoId,mapper.writeValueAsString(evento)).get(5,TimeUnit.SECONDS);
   e.publicado=true;LOG.info("Evento publicado: {} {}",e.tipo,e.id);
  }catch(InterruptedException ex){Thread.currentThread().interrupt();return;}catch(Exception ex){LOG.warn("Evento {} pendente; nova tentativa no próximo ciclo.",e.id);return;}}
 }
 @KafkaListener(topics="credora.eventos.v1",groupId="credora-auditoria-v1") @Transactional
 public void consumir(String mensagem) throws Exception {
  Evento e=mapper.readValue(mensagem,Evento.class);
  if(em.find(EventoConsumidoJpa.class,e.id())!=null)return;
  var x=new EventoConsumidoJpa();x.id=e.id();x.tipo=e.tipo();x.agregadoId=e.agregadoId();x.data=e.data();em.persist(x);LOG.info("Evento consumido: {} {}",e.tipo(),e.id());
 }
 @Transactional(readOnly=true)
 public List<Evento> consumidos(){return em.createQuery("select e from EventoConsumidoJpa e order by e.data desc",EventoConsumidoJpa.class).setMaxResults(100).getResultList().stream().map(e->new Evento(e.id,e.tipo,e.agregadoId,e.data)).toList();}
 @Transactional(readOnly=true)
 public long pendentes(){return em.createQuery("select count(e) from EventoJpa e where e.publicado=false",Long.class).getSingleResult();}
}
