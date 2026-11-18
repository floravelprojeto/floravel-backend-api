package br.com.floravel.floravel.common.config;

import br.com.floravel.floravel.domain.mae.Mae;
import br.com.floravel.floravel.domain.mae.MaeRepository;
import br.com.floravel.floravel.domain.psicologo.Psicologo;
import br.com.floravel.floravel.domain.psicologo.PsicologoRepository;
import br.com.floravel.floravel.domain.rh.Empresa;
import br.com.floravel.floravel.domain.rh.EmpresaRepository;
import br.com.floravel.floravel.domain.rh.LicencaColaboradora;
import br.com.floravel.floravel.domain.rh.LicencaColaboradoraRepository;
import br.com.floravel.floravel.domain.rodaconversa.RodaDeConversa;
import br.com.floravel.floravel.domain.rodaconversa.RodaDeConversaRepository;
import br.com.floravel.floravel.domain.usuario.TipoPerfil;
import br.com.floravel.floravel.domain.usuario.Usuario;
import br.com.floravel.floravel.domain.usuario.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class DemoDayDataSeeder implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final MaeRepository maeRepository;
    private final PsicologoRepository psicologoRepository;
    private final RodaDeConversaRepository rodaRepository;
    private final EmpresaRepository empresaRepository;
    private final LicencaColaboradoraRepository licencaRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (isRunningUnderJUnitTest()) {
            return;
        }
        popularDadosIniciaisSeNecessario();
    }

    @Transactional
    public void popularDadosIniciaisSeNecessario() {
        try {
            // 1. Seed Mãe Padrão (Mariana Silva)
            if (!usuarioRepository.existsByEmail("mariana.silva@email.com")) {
                Usuario userMae = Usuario.builder()
                        .nome("Mariana Silva")
                        .email("mariana.silva@email.com")
                        .senha(passwordEncoder.encode("floravel123"))
                        .telefone("(11) 98765-4321")
                        .cidade("São Paulo")
                        .estado("SP")
                        .fotoUrl("/img/fotomae/6.jpg")
                        .tipoPerfil(TipoPerfil.MAE)
                        .emailVerificado(true)
                        .build();

                Mae mae = Mae.builder()
                        .usuario(userMae)
                        .dataNascimento(LocalDate.of(1996, 5, 20))
                        .build();
                maeRepository.save(mae);
                log.info("[DemoDayDataSeeder] Mãe padrão Mariana Silva inicializada.");
            }

            // 2. Seed Psicóloga Facilitadora (Dra. Helena Souza) e Rodas de Conversa
            if (!usuarioRepository.existsByEmail("helena.souza@floravel.com.br")) {
                Usuario userPsi = Usuario.builder()
                        .nome("Dra. Helena Souza")
                        .email("helena.souza@floravel.com.br")
                        .senha(passwordEncoder.encode("floravel123"))
                        .telefone("(11) 91234-5678")
                        .cidade("São Paulo")
                        .estado("SP")
                        .fotoUrl("/img/fotopsicologo/psicologa1.jpg")
                        .tipoPerfil(TipoPerfil.PSICOLOGO)
                        .emailVerificado(true)
                        .build();

                Psicologo psi = Psicologo.builder()
                        .usuario(userPsi)
                        .crp("06/142980")
                        .fotoUrl("/img/fotopsicologo/psicologa1.jpg")
                        .biografia("Especialista em Psicologia Perinatal e Parentalidade · USP")
                        .valorConsulta(new BigDecimal("100.00"))
                        .build();
                Psicologo psiSalva = psicologoRepository.save(psi);

                if (rodaRepository.count() == 0) {
                    rodaRepository.save(RodaDeConversa.builder()
                            .psicologo(psiSalva)
                            .tema("Vencendo a Depressão Pós-Parto")
                            .dataHoraInicio(LocalDateTime.now().plusHours(2))
                            .duracaoMinutos(60)
                            .limiteParticipantes(15)
                            .status("AGENDADA")
                            .build());

                    rodaRepository.save(RodaDeConversa.builder()
                            .psicologo(psiSalva)
                            .tema("Sobrecarga Materna e Burnout")
                            .dataHoraInicio(LocalDateTime.now().plusDays(1))
                            .duracaoMinutos(60)
                            .limiteParticipantes(12)
                            .status("AGENDADA")
                            .build());
                }
                log.info("[DemoDayDataSeeder] Dra. Helena Souza e Rodas de Conversa inicializadas.");
            }

            // 3. Seed Empresa B2B & Licenças para demonstração ao vivo do K-Anonimato (K >= 5)
            if (empresaRepository.findByCnpj("12.345.678/0001-90").isEmpty()) {
                Empresa emp = empresaRepository.save(Empresa.builder()
                        .nome("TechMães Brasil S.A.")
                        .cnpj("12.345.678/0001-90")
                        .status("ATIVA")
                        .build());

                // Setor Engenharia: 6 colaboradoras ativas (>= 5 -> exibido individualmente)
                for (int i = 1; i <= 6; i++) {
                    licencaRepository.save(LicencaColaboradora.builder()
                            .empresaId(emp.getId())
                            .nomeColaboradora("Colaboradora Engenharia " + i)
                            .emailCorporativo("eng" + i + "@techmaes.com.br")
                            .departamento("Engenharia")
                            .status("ATIVADA")
                            .tokenConvite("FLR-B2B-ENG-" + i + "-" + UUID.randomUUID())
                            .dataAtivacao(LocalDateTime.now().minusDays(i))
                            .build());
                }

                // Setor Jurídico (2) e Design (2): < 5 colaboradoras -> agrupados no Índice Geral por K-Anonimato
                for (int i = 1; i <= 2; i++) {
                    licencaRepository.save(LicencaColaboradora.builder()
                            .empresaId(emp.getId())
                            .nomeColaboradora("Colaboradora Jurídico " + i)
                            .emailCorporativo("jur" + i + "@techmaes.com.br")
                            .departamento("Jurídico")
                            .status("ATIVADA")
                            .tokenConvite("FLR-B2B-JUR-" + i + "-" + UUID.randomUUID())
                            .dataAtivacao(LocalDateTime.now().minusDays(i))
                            .build());

                    licencaRepository.save(LicencaColaboradora.builder()
                            .empresaId(emp.getId())
                            .nomeColaboradora("Colaboradora Design " + i)
                            .emailCorporativo("des" + i + "@techmaes.com.br")
                            .departamento("Design")
                            .status("ATIVADA")
                            .tokenConvite("FLR-B2B-DES-" + i + "-" + UUID.randomUUID())
                            .dataAtivacao(LocalDateTime.now().minusDays(i))
                            .build());
                }
                log.info("[DemoDayDataSeeder] Empresa B2B e licenças de K-Anonimato inicializadas.");
            }
        } catch (Exception e) {
            log.warn("[DemoDayDataSeeder] Aviso não-bloqueante ao inicializar seed: {}", e.getMessage());
        }
    }

    private boolean isRunningUnderJUnitTest() {
        for (StackTraceElement element : Thread.currentThread().getStackTrace()) {
            String cls = element.getClassName();
            if (cls.startsWith("org.junit.") || cls.startsWith("org.apache.maven.surefire.")) {
                return true;
            }
        }
        return false;
    }
}
