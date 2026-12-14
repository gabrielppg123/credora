package br.com.credora.aplicacao;
import br.com.credora.dominio.Carteira.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
public interface PortaCarteira {
 List<Cliente> clientes(String busca);
 Optional<Cliente> cliente(String id);
 void salvarCliente(Cliente cliente);
 List<Operacao> operacoes(String clienteId);
 Optional<Operacao> operacao(String id);
 void salvarOperacao(Operacao operacao);
 Optional<Parcela> bloquearParcela(String id);
 void registrarPagamento(Pagamento pagamento,BigDecimal novoPago);
 List<Pagamento> pagamentos(String parcelaId);
 List<ParcelaComOperacao> recebiveis(LocalDate de,LocalDate ate,String clienteId,boolean apenasAbertas);
 Resumo resumo(LocalDate hoje);
 void registrarEvento(Evento evento);
 record ParcelaComOperacao(Parcela parcela,String operacaoId,String clienteNome){}
}
