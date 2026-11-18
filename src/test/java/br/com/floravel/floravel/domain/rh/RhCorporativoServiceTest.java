package br.com.floravel.floravel.domain.rh;

import br.com.floravel.floravel.domain.rh.dto.AtivacaoLicencaRequestDTO;
import br.com.floravel.floravel.domain.rh.dto.ConviteLicencaRequestDTO;
import br.com.floravel.floravel.domain.rh.dto.LicencaResponseDTO;
import br.com.floravel.floravel.domain.rh.dto.RelatorioKAnonimatoResponseDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RhCorporativoServiceTest {

    @Mock
    private LicencaColaboradoraRepository licencaRepository;

    @InjectMocks
    private RhCorporativoService rhService;

    @Test
    @DisplayName("Deve aplicar K-Anonimato (K >= 5): exibir setores com >= 5 ativas e agrupar setores com < 5 no Índice Geral")
    void deveAplicarKAnonimatoNosSetoresDaEmpresa() {
        List<LicencaColaboradora> licencas = new ArrayList<>();

        // Engenharia: 6 colaboradoras ativas (>= 5 -> elegível para exibição individual)
        for (int i = 1; i <= 6; i++) {
            licencas.add(LicencaColaboradora.builder()
                    .id("eng-" + i)
                    .empresaId("emp-1")
                    .departamento("Engenharia")
                    .status("ATIVADA")
                    .build());
        }

        // Jurídico: apenas 2 colaboradoras ativas (< 5 -> deve ser ocultado e agrupado no Índice Geral)
        for (int i = 1; i <= 2; i++) {
            licencas.add(LicencaColaboradora.builder()
                    .id("jur-" + i)
                    .empresaId("emp-1")
                    .departamento("Jurídico")
                    .status("ATIVADA")
                    .build());
        }

        // Design: apenas 2 colaboradoras ativas (< 5 -> deve ser ocultado e agrupado no Índice Geral)
        for (int i = 1; i <= 2; i++) {
            licencas.add(LicencaColaboradora.builder()
                    .id("des-" + i)
                    .empresaId("emp-1")
                    .departamento("Design")
                    .status("ATIVADA")
                    .build());
        }

        when(licencaRepository.findByEmpresaId("emp-1")).thenReturn(licencas);

        RelatorioKAnonimatoResponseDTO relatorio = rhService.gerarRelatorioAgregadoKAnonimato("emp-1");

        assertEquals(5, relatorio.getParametroKMinimo());
        assertEquals(10, relatorio.getTotalLicencasAtivadas());
        assertEquals(1, relatorio.getSetoresElegiveis().size());
        assertEquals("Engenharia", relatorio.getSetoresElegiveis().get(0).getNomeSetor());
        assertEquals(6, relatorio.getSetoresElegiveis().get(0).getColaboradorasAtivas());

        // Jurídico (2) + Design (2) = 4 agrupadas no Índice Geral
        assertNotNull(relatorio.getIndiceGeralAgrupadoKAnonimato());
        assertTrue(relatorio.getIndiceGeralAgrupadoKAnonimato().isAgrupadoPorKAnonimato());
        assertEquals(4, relatorio.getIndiceGeralAgrupadoKAnonimato().getColaboradorasAtivas());
    }

    @Test
    @DisplayName("Deve gerar token criptografado de convite e permitir ativação com portabilidade para conta pessoal da mãe")
    void deveEmitirEAtivarConviteComPortabilidade() {
        ConviteLicencaRequestDTO conviteDto = ConviteLicencaRequestDTO.builder()
                .empresaId("emp-1")
                .nomeColaboradora("Ana Paula")
                .emailCorporativo("ana.paula@empresa.com.br")
                .departamento("Operações")
                .build();

        when(licencaRepository.existsByEmpresaIdAndEmailCorporativo("emp-1", "ana.paula@empresa.com.br"))
                .thenReturn(false);
        when(licencaRepository.save(any(LicencaColaboradora.class))).thenAnswer(inv -> {
            LicencaColaboradora l = inv.getArgument(0);
            l.setId("lic-100");
            return l;
        });

        LicencaResponseDTO emitida = rhService.emitirConviteLicenca(conviteDto);
        assertNotNull(emitida.getTokenConvite());
        assertTrue(emitida.getTokenConvite().startsWith("FLR-B2B-"));
        assertEquals("PENDENTE", emitida.getStatus());

        LicencaColaboradora entidadeSalva = LicencaColaboradora.builder()
                .id("lic-100")
                .empresaId("emp-1")
                .nomeColaboradora("Ana Paula")
                .emailCorporativo("ana.paula@empresa.com.br")
                .departamento("Operações")
                .status("PENDENTE")
                .tokenConvite(emitida.getTokenConvite())
                .build();

        when(licencaRepository.findByTokenConvite(emitida.getTokenConvite()))
                .thenReturn(Optional.of(entidadeSalva));

        AtivacaoLicencaRequestDTO ativacaoDto = AtivacaoLicencaRequestDTO.builder()
                .tokenConvite(emitida.getTokenConvite())
                .maeId("mae-pessoal-999")
                .build();

        LicencaResponseDTO ativada = rhService.ativarLicencaComPortabilidade(ativacaoDto);
        assertEquals("ATIVADA", ativada.getStatus());
        assertNotNull(ativada.getDataAtivacao());
    }
}
