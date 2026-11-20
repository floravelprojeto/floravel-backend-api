package br.com.floravel.floravel.modules.rh.service;

import br.com.floravel.floravel.modules.rh.dto.*;
import br.com.floravel.floravel.modules.rh.exception.AcessoNegadoRhException;
import br.com.floravel.floravel.modules.rh.exception.EmpresaNaoEncontradaException;
import br.com.floravel.floravel.modules.rh.exception.LicencaNaoEncontradaException;
import br.com.floravel.floravel.modules.rh.model.Empresa;
import br.com.floravel.floravel.modules.rh.model.LicencaColaboradora;
import br.com.floravel.floravel.modules.rh.repository.EmpresaRepository;
import br.com.floravel.floravel.modules.rh.repository.LicencaColaboradoraRepository;
import br.com.floravel.floravel.modules.usuario.model.TipoPerfil;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import br.com.floravel.floravel.shared.exception.RegraDeNegocioException;
import br.com.floravel.floravel.shared.security.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RhCorporativoServiceTest {

    @Mock
    private LicencaColaboradoraRepository licencaRepository;

    @Mock
    private EmpresaRepository empresaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private RhCorporativoService rhService;

    private JwtService.JwtClaims rhClaims(String usuarioId) {
        return new JwtService.JwtClaims(usuarioId, usuarioId, "FLR-RH0001", "RH");
    }

    @Test
    @DisplayName("Deve aplicar K-Anonimato (K >= 5): exibir setores com >= 5 ativas e agrupar setores com < 5 no Índice Geral")
    void deveAplicarKAnonimatoNosSetoresDaEmpresa() {
        List<LicencaColaboradora> licencas = new ArrayList<>();

        for (int i = 1; i <= 6; i++) {
            licencas.add(LicencaColaboradora.builder()
                    .id("eng-" + i)
                    .empresaId("emp-1")
                    .departamento("Engenharia")
                    .status("ATIVADA")
                    .build());
        }

        for (int i = 1; i <= 2; i++) {
            licencas.add(LicencaColaboradora.builder()
                    .id("jur-" + i)
                    .empresaId("emp-1")
                    .departamento("Jurídico")
                    .status("ATIVADA")
                    .build());
        }

        for (int i = 1; i <= 2; i++) {
            licencas.add(LicencaColaboradora.builder()
                    .id("des-" + i)
                    .empresaId("emp-1")
                    .departamento("Design")
                    .status("ATIVADA")
                    .build());
        }

        when(empresaRepository.existsById("emp-1")).thenReturn(true);
        when(licencaRepository.findByEmpresaId("emp-1")).thenReturn(licencas);

        RelatorioKAnonimatoResponseDTO relatorio = rhService.gerarRelatorioAgregadoKAnonimato("emp-1");

        assertEquals(5, relatorio.getParametroKMinimo());
        assertEquals(10, relatorio.getTotalLicencasAtivadas());
        assertEquals(1, relatorio.getSetoresElegiveis().size());
        assertEquals("Engenharia", relatorio.getSetoresElegiveis().get(0).getNomeSetor());
        assertEquals(6, relatorio.getSetoresElegiveis().get(0).getColaboradorasAtivas());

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

        when(empresaRepository.existsById("emp-1")).thenReturn(true);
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

    @Test
    @DisplayName("Deve obter empresa atual do gestor RH autenticado e bloquear gestor sem vínculo")
    void deveObterEmpresaAtualOuNegarSemVinculo() {
        Usuario rh = Usuario.builder().id("u-rh-1").tipoPerfil(TipoPerfil.RH).empresaId("emp-1").build();
        Empresa emp = Empresa.builder().id("emp-1").nome("TechMães Brasil S.A.").cnpj("12.345.678/0001-90").status("ATIVA").build();

        when(usuarioRepository.findById("u-rh-1")).thenReturn(Optional.of(rh));
        when(empresaRepository.findById("emp-1")).thenReturn(Optional.of(emp));

        EmpresaResponseDTO dto = rhService.obterEmpresaAtual(rhClaims("u-rh-1"));
        assertEquals("emp-1", dto.getId());
        assertEquals("TechMães Brasil S.A.", dto.getNome());

        Usuario rhSemEmpresa = Usuario.builder().id("u-rh-2").tipoPerfil(TipoPerfil.RH).empresaId(null).build();
        when(usuarioRepository.findById("u-rh-2")).thenReturn(Optional.of(rhSemEmpresa));
        assertThrows(AcessoNegadoRhException.class, () -> rhService.obterEmpresaAtual(rhClaims("u-rh-2")));
        assertThrows(AcessoNegadoRhException.class, () -> rhService.obterEmpresaAtual(null));
    }

    @Test
    @DisplayName("Deve atualizar empresa formatando CNPJ de 14 dígitos e rejeitar CNPJ duplicado")
    void deveAtualizarEmpresaEValidarCnpjDuplicado() {
        Usuario rh = Usuario.builder().id("u-rh-1").tipoPerfil(TipoPerfil.RH).empresaId("emp-1").build();
        Empresa emp = Empresa.builder().id("emp-1").nome("Antiga").cnpj("12.345.678/0001-90").status("ATIVA").build();

        when(usuarioRepository.findById("u-rh-1")).thenReturn(Optional.of(rh));
        when(empresaRepository.findById("emp-1")).thenReturn(Optional.of(emp));
        when(empresaRepository.existsByCnpjAndIdNot("98.765.432/0001-10", "emp-1")).thenReturn(false);
        when(empresaRepository.save(any(Empresa.class))).thenAnswer(inv -> inv.getArgument(0));

        AtualizarEmpresaRequestDTO req = AtualizarEmpresaRequestDTO.builder()
                .nome("  TechMães Atualizada  ")
                .cnpj("98765432000110")
                .build();

        EmpresaResponseDTO res = rhService.atualizarEmpresa("emp-1", req, rhClaims("u-rh-1"));
        assertEquals("TechMães Atualizada", res.getNome());
        assertEquals("98.765.432/0001-10", res.getCnpj());

        when(empresaRepository.existsByCnpjAndIdNot("98.765.432/0001-10", "emp-1")).thenReturn(true);
        assertThrows(RegraDeNegocioException.class, () -> rhService.atualizarEmpresa("emp-1", req, rhClaims("u-rh-1")));
    }

    @Test
    @DisplayName("Deve rejeitar acesso cross-tenant anti-IDOR quando RH tenta operar em outra empresa")
    void deveBloquearAcessoCrossTenantAntiIdor() {
        Usuario rhEmpresaA = Usuario.builder().id("u-rh-a").tipoPerfil(TipoPerfil.RH).empresaId("emp-A").build();
        when(usuarioRepository.findById("u-rh-a")).thenReturn(Optional.of(rhEmpresaA));

        JwtService.JwtClaims claimsA = rhClaims("u-rh-a");

        assertThrows(AcessoNegadoRhException.class, () -> rhService.listarLicencasPorEmpresa("emp-B", claimsA));
        assertThrows(AcessoNegadoRhException.class, () -> rhService.gerarRelatorioAgregadoKAnonimato("emp-B", claimsA));

        LicencaColaboradora licencaB = LicencaColaboradora.builder().id("lic-b").empresaId("emp-B").status("PENDENTE").build();
        when(licencaRepository.findById("lic-b")).thenReturn(Optional.of(licencaB));
        assertThrows(AcessoNegadoRhException.class, () -> rhService.revogarLicenca("lic-b", claimsA));
    }

    @Test
    @DisplayName("Deve gerenciar ciclo de vida da licença (reenviar, revogar, reativar PENDENTE/ATIVADA) e bloquear ativação de REVOGADA")
    void deveGerenciarCicloVidaLicencaEValidarRegras() {
        Usuario rh = Usuario.builder().id("u-rh-1").tipoPerfil(TipoPerfil.RH).empresaId("emp-1").build();
        when(usuarioRepository.findById("u-rh-1")).thenReturn(Optional.of(rh));
        when(licencaRepository.save(any(LicencaColaboradora.class))).thenAnswer(inv -> inv.getArgument(0));
        JwtService.JwtClaims claims = rhClaims("u-rh-1");

        // Reenviar PENDENTE -> OK
        LicencaColaboradora pendente = LicencaColaboradora.builder()
                .id("lic-1").empresaId("emp-1").status("PENDENTE").tokenConvite("FLR-B2B-1").build();
        when(licencaRepository.findById("lic-1")).thenReturn(Optional.of(pendente));
        assertEquals("PENDENTE", rhService.reenviarConviteLicenca("lic-1", claims).getStatus());

        // Revogar PENDENTE -> REVOGADA, reativar -> PENDENTE
        assertEquals("REVOGADA", rhService.revogarLicenca("lic-1", claims).getStatus());
        assertThrows(RegraDeNegocioException.class, () -> rhService.revogarLicenca("lic-1", claims));
        assertThrows(RegraDeNegocioException.class, () -> rhService.reenviarConviteLicenca("lic-1", claims));

        when(licencaRepository.findByTokenConvite("FLR-B2B-1")).thenReturn(Optional.of(pendente));
        AtivacaoLicencaRequestDTO ativDto = AtivacaoLicencaRequestDTO.builder().tokenConvite("FLR-B2B-1").maeId("mae-1").build();
        assertThrows(RegraDeNegocioException.class, () -> rhService.ativarLicencaComPortabilidade(ativDto));

        assertEquals("PENDENTE", rhService.reativarLicenca("lic-1", claims).getStatus());
        assertThrows(RegraDeNegocioException.class, () -> rhService.reativarLicenca("lic-1", claims));

        // Revogar ATIVADA preserva maeId/dataAtivacao e reativar restaura ATIVADA
        LocalDateTime ativadaEm = LocalDateTime.now().minusDays(2);
        LicencaColaboradora ativada = LicencaColaboradora.builder()
                .id("lic-2").empresaId("emp-1").status("ATIVADA").tokenConvite("FLR-B2B-2")
                .maeId("mae-77").dataAtivacao(ativadaEm).build();
        when(licencaRepository.findById("lic-2")).thenReturn(Optional.of(ativada));

        assertThrows(RegraDeNegocioException.class, () -> rhService.reenviarConviteLicenca("lic-2", claims));
        rhService.revogarLicenca("lic-2", claims);
        assertEquals("mae-77", ativada.getMaeId());
        assertEquals(ativadaEm, ativada.getDataAtivacao());

        LicencaResponseDTO reativada = rhService.reativarLicenca("lic-2", claims);
        assertEquals("ATIVADA", reativada.getStatus());

        // 404 para licença e empresa desconhecidas
        when(licencaRepository.findById("inexistente")).thenReturn(Optional.empty());
        assertThrows(LicencaNaoEncontradaException.class, () -> rhService.revogarLicenca("inexistente", claims));

        when(empresaRepository.existsById("emp-1")).thenReturn(false);
        assertThrows(EmpresaNaoEncontradaException.class, () -> rhService.listarLicencasPorEmpresa("emp-1", claims));
    }
}
