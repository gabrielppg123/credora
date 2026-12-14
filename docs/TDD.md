# Regras de domínio — Red, Green, Refactor

A classe `RegraCredito` concentra cálculos monetários e validações de pagamento em Java puro. Os testes de domínio permitem modificar essas regras sem depender de banco, broker ou interface.

O teste `rejeitaPagamentoAcimaDoSaldo` documenta o comportamento esperado: o pagamento não pode superar o saldo da parcela.

## Roteiro reproduzível

Em uma branch ou cópia de trabalho separada:

1. **Red:** introduza temporariamente uma alteração que remova a rejeição de sobrepagamento e execute `mvn -f backend/pom.xml -Dtest=RegraCreditoTest#rejeitaPagamentoAcimaDoSaldo test`. O teste deve detectar a regressão.
2. **Green:** restaure a validação e execute novamente o teste.
3. **Refactor:** preserve a normalização monetária centralizada e execute `mvn -f backend/pom.xml verify` para verificar os demais testes e cenários Cucumber.

Esse roteiro demonstra a utilização do ciclo Red–Green–Refactor na evolução das regras de negócio e mantém os testes como proteção contra regressões.
