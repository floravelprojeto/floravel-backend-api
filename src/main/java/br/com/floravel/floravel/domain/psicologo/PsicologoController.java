package br.com.floravel.floravel.domain.psicologo;

import br.com.floravel.floravel.domain.psicologo.dto.CadastroPsicologoRequestDTO;
import br.com.floravel.floravel.domain.psicologo.dto.PsicologoResponseDTO;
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
}
