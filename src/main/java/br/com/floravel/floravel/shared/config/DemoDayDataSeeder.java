package br.com.floravel.floravel.shared.config;

import br.com.floravel.floravel.modules.mae.model.Mae;
import br.com.floravel.floravel.modules.mae.repository.MaeRepository;
import br.com.floravel.floravel.modules.psicologo.model.Psicologo;
import br.com.floravel.floravel.modules.psicologo.repository.PsicologoRepository;
import br.com.floravel.floravel.modules.rh.model.Empresa;
import br.com.floravel.floravel.modules.rh.repository.EmpresaRepository;
import br.com.floravel.floravel.modules.rh.model.LicencaColaboradora;
import br.com.floravel.floravel.modules.rh.repository.LicencaColaboradoraRepository;
import br.com.floravel.floravel.modules.rodaconversa.model.RodaDeConversa;
import br.com.floravel.floravel.modules.rodaconversa.repository.RodaDeConversaRepository;
import br.com.floravel.floravel.modules.usuario.model.TipoPerfil;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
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

    @Value("${floravel.demo.rh-email:rh@techmaes.com.br}")
    private String rhDemoEmail;

    @Value("${floravel.demo.rh-password:}")
    private String rhDemoPassword;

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
                        .especialidade("Psicologia Perinatal & Parentalidade")
                        .abordagem("Psicanálise & Escuta Perinatal")
                        .biografia("Psicóloga perinatal dedicada a acolher mães na gestação, puerpério e retorno ao trabalho. Acredito em uma escuta ética, calorosa e livre de julgamentos para fortalecer a saúde emocional materna.")
                        .graduacoes(java.util.List.of(
                                "Graduação em Psicologia — Universidade de São Paulo (USP)",
                                "Especialização em Psicologia Perinatal e da Parentalidade — Instituto Gerar",
                                "Formação em Acolhimento ao Luto Gestacional e Neonatal — PUC-SP"
                        ))
                        .diasDisponiveis(java.util.List.of("Segunda", "Quarta", "Sexta"))
                        .horariosDisponiveis(java.util.List.of("09:00", "14:30", "16:00", "18:30"))
                        .duracaoSessaoMinutos(50)
                        .recorrenciaSemanal(true)
                        .modalidadeVaga("Fundo Solidário Florável (Gratuito) & Valor Social")
                        .medalhasConquistadas(java.util.List.of("guardia-puerperio", "escuta-5-estrelas", "facilitadora-rodas", "anjo-fundo-solidario", "sigilo-etico-cfp"))
                        .patenteDestaque("guardia-puerperio")
                        .maesAtendidasCount(12)
                        .estrelasRecebidasCount(58)
                        .rodasConduzidasCount(18)
                        .atendimentosSociaisCount(21)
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
            Empresa empresaDemo = empresaRepository.findByCnpj("12.345.678/0001-90").orElse(null);
            if (empresaDemo == null) {
                empresaDemo = empresaRepository.save(Empresa.builder()
                        .nome("TechMães Brasil S.A.")
                        .cnpj("12.345.678/0001-90")
                        .status("ATIVA")
                        .build());

                // Setor Engenharia: 6 colaboradoras ativas (>= 5 -> exibido individualmente)
                for (int i = 1; i <= 6; i++) {
                    licencaRepository.save(LicencaColaboradora.builder()
                            .empresaId(empresaDemo.getId())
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
                            .empresaId(empresaDemo.getId())
                            .nomeColaboradora("Colaboradora Jurídico " + i)
                            .emailCorporativo("jur" + i + "@techmaes.com.br")
                            .departamento("Jurídico")
                            .status("ATIVADA")
                            .tokenConvite("FLR-B2B-JUR-" + i + "-" + UUID.randomUUID())
                            .dataAtivacao(LocalDateTime.now().minusDays(i))
                            .build());

                    licencaRepository.save(LicencaColaboradora.builder()
                            .empresaId(empresaDemo.getId())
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

            // 3b. Seed/vínculo de Gestor RH B2B via propriedades externalizadas (zero senha hardcoded)
            String emailRh = (rhDemoEmail != null && !rhDemoEmail.isBlank())
                    ? rhDemoEmail.trim().toLowerCase()
                    : "rh@techmaes.com.br";
            Optional<Usuario> rhExistente = usuarioRepository.findByEmail(emailRh);
            if (rhExistente.isPresent()) {
                Usuario usuarioRh = rhExistente.get();
                if (usuarioRh.getEmpresaId() == null || usuarioRh.getEmpresaId().isBlank()) {
                    usuarioRh.setEmpresaId(empresaDemo.getId());
                    usuarioRepository.save(usuarioRh);
                    log.info("[DemoDayDataSeeder] Usuário RH demo vinculado à empresa {}.", empresaDemo.getNome());
                }
            } else if (rhDemoPassword != null && !rhDemoPassword.isBlank()) {
                Usuario novoRh = Usuario.builder()
                        .nome("Gestão RH TechMães")
                        .email(emailRh)
                        .senha(passwordEncoder.encode(rhDemoPassword))
                        .tipoPerfil(TipoPerfil.RH)
                        .emailVerificado(true)
                        .empresaId(empresaDemo.getId())
                        .build();
                usuarioRepository.save(novoRh);
                log.info("[DemoDayDataSeeder] Usuário RH demo {} inicializado e vinculado à empresa {}.", emailRh, empresaDemo.getNome());
            } else {
                log.info("[DemoDayDataSeeder] floravel.demo.rh-password não configurada; criação automática de usuário RH demo ignorada.");
            }

            // 4. Garantir código público opaco (FLR-XXXXXX) para quaisquer usuários legados já salvos
            usuarioRepository.findAll().forEach(u -> {
                if (u.getCodigoPublico() == null || u.getCodigoPublico().isBlank()) {
                    u.setCodigoPublico(br.com.floravel.floravel.shared.util.CodigoPublicoUtil.gerarCodigoPublico());
                    usuarioRepository.save(u);
                }
            });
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
