package br.edu.ifrn.chamados.controller;

import br.edu.ifrn.chamados.dto.PaginaResponse;
import br.edu.ifrn.chamados.dto.CategoriaResponse;
import br.edu.ifrn.chamados.dto.SetorRequest;
import br.edu.ifrn.chamados.dto.SetorResponse;
import br.edu.ifrn.chamados.service.CategoriaService;
import br.edu.ifrn.chamados.service.SetorService;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/setores")
@RequiredArgsConstructor
public class SetorController {

    private final SetorService setorService;
    private final CategoriaService categoriaService;

    @PostMapping
        public ResponseEntity<SetorResponse> criar(
            @Validated(SetorRequest.Criacao.class) @RequestBody SetorRequest request
        ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(setorService.criar(request));
    }

    @GetMapping
    public ResponseEntity<PaginaResponse<SetorResponse>> listar(
            @RequestParam(required = false) String nome,
            Pageable pageable
    ) {
        return ResponseEntity.ok(PaginaResponse.from(setorService.listar(nome, pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SetorResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(setorService.buscarPorId(id));
    }

    @GetMapping("/{id}/categorias")
    public ResponseEntity<PaginaResponse<CategoriaResponse>> listarCategorias(
            @PathVariable Long id,
            Pageable pageable
    ) {
        return ResponseEntity.ok(PaginaResponse.from(categoriaService.listarPorSetor(id, pageable)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SetorResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody SetorRequest request
    ) {
        return ResponseEntity.ok(setorService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        setorService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}