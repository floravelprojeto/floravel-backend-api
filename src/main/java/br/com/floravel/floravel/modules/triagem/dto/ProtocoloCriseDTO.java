package br.com.floravel.floravel.modules.triagem.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProtocoloCriseDTO {

    private boolean ativo;
    private String diretrizVisual;
    private String mensagemEmpatica;
    private String atalhoCvvLigacao;
    private String atalhoCvvChatSilencioso;
    private String atalhoSamu;
    private String mensagemAnjoDaGuarda;

    public static ProtocoloCriseDTO criarPadrao(String nomeMae, boolean ativo) {
        if (!ativo) {
            return ProtocoloCriseDTO.builder()
                    .ativo(false)
                    .build();
        }
        String primeiroNome = (nomeMae != null && !nomeMae.isBlank())
                ? nomeMae.trim().split("\\s+")[0]
                : "Mãe";

        return ProtocoloCriseDTO.builder()
                .ativo(true)
                .diretrizVisual("DESIGN_CALMO_SEM_ALARME")
                .mensagemEmpatica(primeiroNome + ", respire fundo. Essa dor e esse peso têm acolhimento. Você não é uma mãe ruim e você não está sozinha.")
                .atalhoCvvLigacao("tel:188")
                .atalhoCvvChatSilencioso("https://www.cvv.org.br/chat/")
                .atalhoSamu("tel:192")
                .mensagemAnjoDaGuarda("Olá! A " + primeiroNome + " está precisando de um abraço carinhoso agora. Você pode mandar uma mensagem para ela?")
                .build();
    }
}
