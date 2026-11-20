package br.com.floravel.floravel.modules.reuniao.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EstadoSalaResponseDTO {
    private String salaId;
    private String jitsiRoomName;
    private String statusSala;
    private boolean disjuntorAcionado;
    private String usuarioIsoladoDisjuntor;
    private List<ParticipanteSalaDTO> participantes;
    private List<MensagemSalaDTO> mensagens;
}
