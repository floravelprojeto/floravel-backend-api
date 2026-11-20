package br.com.floravel.floravel.modules.psicologo.controller;

import br.com.floravel.floravel.modules.psicologo.service.PsicologoService;

import br.com.floravel.floravel.modules.psicologo.dto.AgendaPsicologoDTO;
import br.com.floravel.floravel.modules.psicologo.dto.AtualizarPsicologoRequestDTO;
import br.com.floravel.floravel.modules.psicologo.dto.CadastroPsicologoRequestDTO;
import br.com.floravel.floravel.modules.psicologo.dto.PsicologoResponseDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/psicologos")
@RequiredArgsConstructor
public class PsicologoController {

    private final PsicologoService psicologoService;

    @PostMapping
    public ResponseEntity<PsicologoResponseDTO> cadastrar(@Valid @RequestBody CadastroPsicologoRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(psicologoService.cadastrarPsicologo(dto));
    }

    @GetMapping
    public ResponseEntity<List<PsicologoResponseDTO>> listarTodas() {
        return ResponseEntity.ok(psicologoService.listarTodas());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PsicologoResponseDTO> buscarPorId(@PathVariable String id) {
        return ResponseEntity.ok(psicologoService.buscarPorId(id));
    }

    @GetMapping("/email/{email}")
    public ResponseEntity<PsicologoResponseDTO> buscarPorEmail(@PathVariable String email) {
        return ResponseEntity.ok(psicologoService.buscarPorEmail(email));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PsicologoResponseDTO> atualizarPerfil(
            @PathVariable String id,
            @Valid @RequestBody AtualizarPsicologoRequestDTO dto
    ) {
        return ResponseEntity.ok(psicologoService.atualizarPerfil(id, dto));
    }

    @GetMapping("/{id}/agenda")
    public ResponseEntity<AgendaPsicologoDTO> buscarAgenda(@PathVariable String id) {
        return ResponseEntity.ok(psicologoService.buscarAgenda(id));
    }

    @PutMapping("/{id}/agenda")
    public ResponseEntity<AgendaPsicologoDTO> atualizarAgenda(
            @PathVariable String id,
            @RequestBody AgendaPsicologoDTO dto
    ) {
        return ResponseEntity.ok(psicologoService.atualizarAgenda(id, dto));
    }
}
