package br.com.credora.infra.web;
import br.com.credora.aplicacao.ServicoCarteira;
import br.com.credora.dominio.Carteira.*;
import br.com.credora.infra.persistencia.EventosJpa;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api")
public class ApiCarteira {
 private final ServicoCarteira servico;private final EventosJpa eventos;
 public ApiCarteira(ServicoCarteira servico,EventosJpa eventos){this.servico=servico;this.eventos=eventos;}
 record ClienteEntrada(@NotBlank @Size(max=120) String nome,@Email @Size(max=160) String email,@Size(max=30) String telefone){}
 record CreditoEntrada(@NotBlank String clienteId,@NotNull @DecimalMin("0.01") @Digits(integer=9,fraction=2) BigDecimal principal,@NotNull @DecimalMin("0.00") @DecimalMax("100.00") @Digits(integer=3,fraction=2) BigDecimal taxaTotal,@Min(1) @Max(60) int quantidade,@NotNull LocalDate primeiroVencimento){}
 record PagamentoEntrada(@NotNull @DecimalMin("0.01") @Digits(integer=10,fraction=2) BigDecimal valor,@NotBlank String forma){}
 public record ParcelaSaida(String id,int numero,LocalDate vencimento,BigDecimal valor,BigDecimal pago,BigDecimal saldo,String situacao){static ParcelaSaida de(Parcela p){return new ParcelaSaida(p.id(),p.numero(),p.vencimento(),p.valor(),p.pago(),p.saldo(),p.situacao(LocalDate.now()));}}
 public record OperacaoSaida(String id,String clienteId,String clienteNome,LocalDate data,BigDecimal principal,BigDecimal taxaTotal,BigDecimal total,BigDecimal saldo,List<ParcelaSaida> parcelas){static OperacaoSaida de(Operacao o){return new OperacaoSaida(o.id(),o.clienteId(),o.clienteNome(),o.data(),o.principal(),o.taxaTotal(),o.total(),o.parcelas().stream().map(Parcela::saldo).reduce(BigDecimal.ZERO,BigDecimal::add),o.parcelas().stream().map(ParcelaSaida::de).toList());}}
 public record RecebivelSaida(String operacaoId,String clienteNome,ParcelaSaida parcela){}
 @GetMapping("/sessao") public Map<String,Object> sessao(Authentication a){return Map.of("usuario",a.getName(),"admin",a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_ADMIN")));}
 @GetMapping("/resumo") public Resumo resumo(){return servico.resumo();}
 @GetMapping("/clientes") public List<Cliente> clientes(@RequestParam(defaultValue="") String busca){return servico.clientes(busca);}
 @PostMapping(value="/clientes",consumes="application/json") @ResponseStatus(HttpStatus.CREATED) public Cliente criar(@Valid @RequestBody ClienteEntrada e){return servico.salvarCliente(null,e.nome(),e.email(),e.telefone());}
 @PutMapping(value="/clientes/{id}",consumes="application/json") public Cliente editar(@PathVariable String id,@Valid @RequestBody ClienteEntrada e){return servico.salvarCliente(id,e.nome(),e.email(),e.telefone());}
 @GetMapping("/operacoes") public List<OperacaoSaida> operacoes(@RequestParam(required=false) String clienteId){return servico.operacoes(clienteId).stream().map(OperacaoSaida::de).toList();}
 @GetMapping("/operacoes/{id}") public OperacaoSaida operacao(@PathVariable String id){return OperacaoSaida.de(servico.operacao(id));}
 @PostMapping(value="/operacoes",consumes="application/json") @ResponseStatus(HttpStatus.CREATED) public OperacaoSaida criar(@Valid @RequestBody CreditoEntrada e){return OperacaoSaida.de(servico.criarOperacao(e.clienteId(),e.principal(),e.taxaTotal(),e.quantidade(),e.primeiroVencimento()));}
 @GetMapping("/recebiveis") public List<RecebivelSaida> recebiveis(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate de,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate ate,@RequestParam(required=false) String clienteId,@RequestParam(defaultValue="false") boolean abertas){return servico.recebiveis(de,ate,clienteId,abertas).stream().map(p->new RecebivelSaida(p.operacaoId(),p.clienteNome(),ParcelaSaida.de(p.parcela()))).toList();}
 @PostMapping(value="/parcelas/{id}/pagamentos",consumes="application/json") @ResponseStatus(HttpStatus.CREATED) public Pagamento pagar(@PathVariable String id,@Valid @RequestBody PagamentoEntrada e,Authentication a){return servico.pagar(id,e.valor(),e.forma(),a.getName());}
 @GetMapping("/parcelas/{id}/pagamentos") public List<Pagamento> pagamentos(@PathVariable String id){return servico.pagamentos(id);}
 @GetMapping("/eventos") public Map<String,Object> eventos(){return Map.of("pendentes",eventos.pendentes(),"consumidos",eventos.consumidos());}
}
