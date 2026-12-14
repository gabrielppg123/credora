import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Api, Cliente, Operacao, Parcela, Recebivel, Resumo, Pagamento, Evento, Sessao } from './api';
@Component({selector:'app-root',standalone:true,imports:[CommonModule,FormsModule],templateUrl:'./app.component.html'})
export class AppComponent {
 private api=inject(Api);
 sessao:Sessao|null=null; usuario='admin'; senha=''; erro=''; sucesso=''; ocupado=false;
 menus=[{id:'inicio',nome:'Visão geral',icone:'▦'},{id:'clientes',nome:'Clientes',icone:'◎'},{id:'operacoes',nome:'Operações de crédito',icone:'▤'},{id:'recebiveis',nome:'Recebíveis',icone:'◷'},{id:'eventos',nome:'Eventos Kafka',icone:'⇄'}];
 aba='inicio'; resumo:Resumo|null=null; clientes:Cliente[]=[]; operacoes:Operacao[]=[]; recebiveis:Recebivel[]=[]; eventos:Evento[]=[]; pendentes=0;
 busca=''; filtroCliente=''; de=''; ate=''; abertas=true; operacao:Operacao|null=null; parcela:Parcela|null=null; pagamentos:Pagamento[]=[];
 clienteForm={id:'',nome:'',email:'',telefone:''}; mostraCliente=false; mostraCredito=false;
 credito={clienteId:'',principal:1000,taxaTotal:6,quantidade:6,primeiroVencimento:this.hoje()};
 valorPagamento=0; forma='PIX';
 hoje(){const d=new Date();return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`;}
 moeda(v:number){return new Intl.NumberFormat('pt-BR',{style:'currency',currency:'BRL'}).format(v??0);}
 data(v:string){return v?new Date(v.length===10?v+'T12:00:00':v).toLocaleDateString('pt-BR'): '—';}
 dataHora(v:string){return new Date(v).toLocaleString('pt-BR');}
 status(s:string){return ({LIQUIDADA:'Liquidada',VENCIDA:'Vencida',PARCIAL:'Parcial',ABERTA:'Em aberto'} as Record<string,string>)[s]||s;}
 titulo(){return this.menus.find(m=>m.id===this.aba)?.nome||'';}
 async executar(fn:()=>Promise<void>){if(this.ocupado)return;this.ocupado=true;this.erro='';this.sucesso='';try{await fn();}catch(e:any){this.erro=e.status===401?'Usuário ou senha inválidos.':e.status===403?'Seu perfil não tem permissão para essa operação.':e.error?.mensagem||'Não foi possível concluir. Confira o serviço e tente novamente.';}finally{this.ocupado=false;}}
 entrar(){return this.executar(async()=>{this.sessao=await this.api.autenticar(this.usuario,this.senha);this.senha='';this.aba='inicio';await this.carregar();});}
 sair(){this.api.sair();this.sessao=null;this.senha='';this.erro='';this.sucesso='';this.operacao=null;this.parcela=null;this.mostraCliente=false;this.mostraCredito=false;}
 ir(aba:string){return this.executar(async()=>{this.aba=aba;this.operacao=null;this.parcela=null;this.mostraCliente=false;this.mostraCredito=false;await this.carregar();});}
 atualizar(){return this.executar(()=>this.carregar());}
 async carregar(){
  if(this.aba==='inicio'){this.resumo=await this.api.get<Resumo>('/resumo');this.recebiveis=await this.api.get<Recebivel[]>('/recebiveis',{abertas:'true'});}
  if(this.aba==='clientes')this.clientes=await this.api.get<Cliente[]>('/clientes',{busca:this.busca});
  if(this.aba==='operacoes'){this.clientes=await this.api.get<Cliente[]>('/clientes');this.operacoes=await this.api.get<Operacao[]>('/operacoes',this.filtroCliente?{clienteId:this.filtroCliente}:{});}
  if(this.aba==='recebiveis'){this.clientes=await this.api.get<Cliente[]>('/clientes');const f:Record<string,string>={abertas:String(this.abertas)};if(this.de)f['de']=this.de;if(this.ate)f['ate']=this.ate;if(this.filtroCliente)f['clienteId']=this.filtroCliente;this.recebiveis=await this.api.get<Recebivel[]>('/recebiveis',f);}
  if(this.aba==='eventos'){const r=await this.api.get<{pendentes:number;consumidos:Evento[]}>('/eventos');this.eventos=r.consumidos;this.pendentes=r.pendentes;}
 }
 novoCliente(c?:Cliente){this.clienteForm=c?{...c}:{id:'',nome:'',email:'',telefone:''};this.mostraCliente=true;}
 salvarCliente(){return this.executar(async()=>{const {id,...dados}=this.clienteForm;if(id)await this.api.put('/clientes/'+id,dados);else await this.api.post('/clientes',dados);this.mostraCliente=false;await this.carregar();this.sucesso='Cliente salvo com sucesso.';});}
 novoCredito(){this.credito={clienteId:this.filtroCliente||this.clientes[0]?.id||'',principal:1000,taxaTotal:6,quantidade:6,primeiroVencimento:this.hoje()};this.mostraCredito=true;}
 totalPrevisto(){return Math.round(Number(this.credito.principal)*(1+Number(this.credito.taxaTotal)/100)*100)/100;}
 salvarCredito(){return this.executar(async()=>{const op=await this.api.post<Operacao>('/operacoes',this.credito);this.mostraCredito=false;await this.carregar();this.operacao=op;this.sucesso='Crédito contratado e parcelas geradas.';});}
 abrirOperacao(id:string){return this.executar(async()=>{this.parcela=null;this.operacao=await this.api.get<Operacao>('/operacoes/'+id);});}
 abrirParcela(p:Parcela){return this.executar(async()=>{this.parcela=p;this.valorPagamento=p.saldo;this.forma='PIX';this.pagamentos=await this.api.get<Pagamento[]>('/parcelas/'+p.id+'/pagamentos');});}
 fecharDetalhe(){this.operacao=null;this.parcela=null;}
 pagar(){return this.executar(async()=>{if(!this.parcela)return;const id=this.parcela.id;await this.api.post('/parcelas/'+id+'/pagamentos',{valor:this.valorPagamento,forma:this.forma});this.parcela=null;if(this.operacao)this.operacao=await this.api.get<Operacao>('/operacoes/'+this.operacao.id);await this.carregar();this.sucesso='Pagamento registrado. Saldo atualizado.';});}
 percentual(recebido:number,total:number){return total?Math.min(100,Math.round(recebido/total*100)):0;}
}
