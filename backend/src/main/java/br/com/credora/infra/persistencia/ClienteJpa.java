package br.com.credora.infra.persistencia;
import jakarta.persistence.*;
@Entity @Table(name="clientes")
public class ClienteJpa {
 @Id @Column(length=36) String id;
 @Column(nullable=false,length=120) String nome;
 @Column(length=160) String email;
 @Column(length=30) String telefone;
 protected ClienteJpa(){}
}
