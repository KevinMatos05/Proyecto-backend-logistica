package ar.edu.utn.frc.logistica.controllers;

import ar.edu.utn.frc.logistica.dtos.CrearDepositoDTO;
import ar.edu.utn.frc.logistica.dtos.DepositoResponseDTO;
import ar.edu.utn.frc.logistica.entities.Deposito;
import ar.edu.utn.frc.logistica.mappers.LogisticaMapper;
import ar.edu.utn.frc.logistica.services.DepositoService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/depositos")
public class DepositoController {

    @Autowired
    private DepositoService depositoService;

    @GetMapping
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<List<DepositoResponseDTO>> getAllDepositos() {
        List<DepositoResponseDTO> depositos = depositoService.findAll()
            .stream()
            .map(LogisticaMapper::toDepositoDTO)
            .collect(Collectors.toList());
        return ResponseEntity.ok(depositos);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<DepositoResponseDTO> getDepositoById(@PathVariable Long id) {
        Deposito deposito = depositoService.findById(id);
        if (deposito == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(LogisticaMapper.toDepositoDTO(deposito));
    }

    @PostMapping
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<DepositoResponseDTO> createDeposito(@Valid @RequestBody CrearDepositoDTO dto) {
        Deposito deposito = LogisticaMapper.toDeposito(dto);
        Deposito saved = depositoService.save(deposito);
        return ResponseEntity.ok(LogisticaMapper.toDepositoDTO(saved));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<DepositoResponseDTO> updateDeposito(@PathVariable Long id, @Valid @RequestBody CrearDepositoDTO dto) {
        Deposito deposito = LogisticaMapper.toDeposito(dto);
        deposito.setId(id);
        Deposito updated = depositoService.save(deposito);
        return ResponseEntity.ok(LogisticaMapper.toDepositoDTO(updated));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<Void> deleteDeposito(@PathVariable Long id) {
        depositoService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
