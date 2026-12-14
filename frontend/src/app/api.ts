import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
export interface Cliente {id:string;nome:string;email:string;telefone:string}
export interface Parcela {id:string;numero:number;vencimento:string;valor:number;pago:number;saldo:number;situacao:string}
export interface Operacao {id:string;clienteId:string;clienteNome:string;data:string;principal:number;taxaTotal:number;total:number;saldo:number;parcelas:Parcela[]}
export interface Recebivel {operacaoId:string;clienteNome:string;parcela:Parcela}
export interface Resumo {clientes:number;operacoes:number;principal:number;contratado:number;recebido:number;vencido:number;saldo:number}
export interface Pagamento {id:string;parcelaId:string;valor:number;data:string;forma:string;responsavel:string}
export interface Evento {id:string;tipo:string;agregadoId:string;data:string}
export interface Sessao {usuario:string;admin:boolean}
@Injectable({providedIn:'root'})
export class Api {
 private http=inject(HttpClient);private credencial='';
 autenticar(usuario:string,senha:string){this.credencial='Basic '+btoa(String.fromCharCode(...new TextEncoder().encode(usuario+':'+senha)));return this.get<Sessao>('/sessao');}
 sair(){this.credencial='';}
 private cabecalho(){return new HttpHeaders({Authorization:this.credencial,'X-Requested-With':'XMLHttpRequest'});}
 get<T>(rota:string,filtros:Record<string,string>={}){return firstValueFrom(this.http.get<T>('/api'+rota,{headers:this.cabecalho(),params:new HttpParams({fromObject:filtros})}));}
 post<T>(rota:string,corpo:unknown){return firstValueFrom(this.http.post<T>('/api'+rota,corpo,{headers:this.cabecalho()}));}
 put<T>(rota:string,corpo:unknown){return firstValueFrom(this.http.put<T>('/api'+rota,corpo,{headers:this.cabecalho()}));}
}
