package br.com.floravel.floravel.modules.reuniao.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MensagemSalaDTO {
    private String id;
    private String sender;
    private String text;
    private String time;
    private boolean isHost;
}
