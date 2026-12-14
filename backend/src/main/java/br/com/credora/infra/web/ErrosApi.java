package br.com.credora.infra.web;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
@RestControllerAdvice
public class ErrosApi {
 @ExceptionHandler(IllegalArgumentException.class) ResponseEntity<Map<String,String>> invalido(IllegalArgumentException e){return ResponseEntity.badRequest().body(Map.of("mensagem",e.getMessage()));}
 @ExceptionHandler(NoSuchElementException.class) ResponseEntity<Map<String,String>> ausente(NoSuchElementException e){return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("mensagem",e.getMessage()));}
 @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<Map<String,String>> campos(MethodArgumentNotValidException e){String msg=e.getBindingResult().getFieldErrors().stream().map(f->f.getField()+": "+f.getDefaultMessage()).reduce((a,b)->a+"; "+b).orElse("Dados inválidos.");return ResponseEntity.badRequest().body(Map.of("mensagem",msg));}
 @ExceptionHandler(HttpMessageNotReadableException.class) ResponseEntity<Map<String,String>> json(){return ResponseEntity.badRequest().body(Map.of("mensagem","Verifique os valores e datas informados."));}
}
