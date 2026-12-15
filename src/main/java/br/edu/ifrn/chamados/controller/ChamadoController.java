package br.edu.ifrn.chamados.controller;

import br.edu.ifrn.chamados.dto.ChamadoRequest;
import br.edu.ifrn.chamados.dto.ChamadoResponse;
import br.edu.ifrn.chamados.dto.ChamadoResumoResponse;
import br.edu.ifrn.chamados.dto.PaginaResponse;
import br.edu.ifrn.chamados.dto.ResolverChamadoRequest;
import br.edu.ifrn.chamados.dto.InteracaoRequest;
import br.edu.ifrn.chamados.dto.InteracaoResponse;
import br.edu.ifrn.chamados.model.Prioridade;
import br.edu.ifrn.chamados.model.StatusChamado;
import br.edu.ifrn.chamados.model.Usuario;
import br.edu.ifrn.chamados.service.ChamadoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import lombok.RequiredArgsConstructor;

import java.time.LocalDate;

@RestController
@RequestMapping("/chamados")
@RequiredArgsConstructor
public class ChamadoController {

    private final ChamadoService chamadoService;

    @PostMapping
    public ResponseEntity<ChamadoResponse> criar(
            @Valid @RequestBody ChamadoRequest request,
            @AuthenticationPrincipal Usuario usuarioAutenticado
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(chamadoService.criar(request, usuarioAutenticado));
    }

    @GetMapping
    public ResponseEntity<PaginaResponse<ChamadoResumoResponse>> listar(
            @RequestParam(required = false) StatusChamado status,
            @RequestParam(required = false) Prioridade prioridade,
            @RequestParam(required = false) Long setorId,
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) Long solicitanteId,
            @RequestParam(required = false) Long tecnicoId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            Pageable pageable,
            @AuthenticationPrincipal Usuario usuarioAutenticado
    ) {
        return ResponseEntity.ok(PaginaResponse.from(chamadoService.listar(
                status,
                prioridade,
                setorId,
                categoriaId,
                solicitanteId,
                tecnicoId,
                dataInicio,
                dataFim,
                pageable,
                usuarioAutenticado
        )));
    }

    @GetMapping("/{id}")
            public ResponseEntity<ChamadoResponse> buscarPorId(
                @PathVariable Long id,
                @AuthenticationPrincipal Usuario usuarioAutenticado
            ) {
            return ResponseEntity.ok(chamadoService.buscarPorId(id, usuarioAutenticado));
    }

    @PostMapping("/{id}/interacoes")
    public ResponseEntity<InteracaoResponse> registrarInteracao(
            @PathVariable Long id,
            @Valid @RequestBody InteracaoRequest request,
            @AuthenticationPrincipal Usuario usuarioAutenticado
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(chamadoService.registrarInteracao(id, request, usuarioAutenticado));
    }

    @PatchMapping("/{id}/assumir")
    public ResponseEntity<ChamadoResponse> assumir(
            @PathVariable Long id,
            @AuthenticationPrincipal Usuario usuarioAutenticado
    ) {
        return ResponseEntity.ok(chamadoService.assumir(id, usuarioAutenticado));
    }

    @PatchMapping("/{id}/resolver")
    public ResponseEntity<ChamadoResponse> resolver(
            @PathVariable Long id,
            @Valid @RequestBody ResolverChamadoRequest request,
            @AuthenticationPrincipal Usuario usuarioAutenticado
    ) {
        return ResponseEntity.ok(chamadoService.resolver(id, request.solucao(), usuarioAutenticado));
    }

    @PatchMapping("/{id}/cancelar")
    public ResponseEntity<ChamadoResponse> cancelar(
            @PathVariable Long id,
            @AuthenticationPrincipal Usuario usuarioAutenticado
    ) {
        return ResponseEntity.ok(chamadoService.cancelar(id, usuarioAutenticado));
    }
}