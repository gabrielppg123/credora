# language: pt
Funcionalidade: Recebimento de parcelas
  Cenário: Pagamento parcial
    Dado uma parcela de 100 reais com 20 reais pagos
    Quando registro um pagamento de 30 reais
    Então o saldo deve ser 50 reais
  Cenário: Pagamento acima do saldo
    Dado uma parcela de 100 reais com 80 reais pagos
    Quando registro um pagamento de 21 reais
    Então o pagamento deve ser rejeitado
