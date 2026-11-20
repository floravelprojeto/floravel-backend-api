package br.com.floravel.floravel.modules.rh;

import br.com.floravel.floravel.modules.rh.model.Empresa;
import br.com.floravel.floravel.modules.rh.repository.EmpresaRepository;
import br.com.floravel.floravel.modules.rh.repository.LicencaColaboradoraRepository;
import br.com.floravel.floravel.modules.usuario.model.TipoPerfil;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import br.com.floravel.floravel.shared.config.DemoDayDataSeeder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class DemoDayDataSeederRhTest {

    @Autowired
    private DemoDayDataSeeder seeder;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private LicencaColaboradoraRepository licencaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanRhSeed() {
        usuarioRepository.findByEmail("rh@techmaes.com.br").ifPresent(usuarioRepository::delete);
        empresaRepository.findByCnpj("12.345.678/0001-90").ifPresent(emp -> {
            licencaRepository.deleteAll(licencaRepository.findByEmpresaId(emp.getId()));
            empresaRepository.delete(emp);
        });
        ReflectionTestUtils.setField(seeder, "rhDemoEmail", "rh@techmaes.com.br");
        ReflectionTestUtils.setField(seeder, "rhDemoPassword", "");
    }

    @Test
    @DisplayName("Deve criar TechMães Brasil S.A. sem criar usuário RH quando floravel.demo.rh-password estiver em branco")
    void naoDeveCriarUsuarioRhSemSenhaConfigurada() {
        seeder.popularDadosIniciaisSeNecessario();

        Optional<Empresa> empresa = empresaRepository.findByCnpj("12.345.678/0001-90");
        assertTrue(empresa.isPresent());
        assertEquals("TechMães Brasil S.A.", empresa.get().getNome());
        assertTrue(usuarioRepository.findByEmail("rh@techmaes.com.br").isEmpty());
    }

    @Test
    @DisplayName("Deve criar e vincular usuário RH demo quando floravel.demo.rh-password estiver configurada")
    void deveCriarEVincularUsuarioRhComSenhaConfigurada() {
        ReflectionTestUtils.setField(seeder, "rhDemoPassword", "SenhaTesteSegura!2026");

        seeder.popularDadosIniciaisSeNecessario();

        Empresa empresa = empresaRepository.findByCnpj("12.345.678/0001-90").orElseThrow();
        Usuario rh = usuarioRepository.findByEmail("rh@techmaes.com.br").orElseThrow();

        assertEquals(TipoPerfil.RH, rh.getTipoPerfil());
        assertTrue(Boolean.TRUE.equals(rh.getEmailVerificado()));
        assertEquals(empresa.getId(), rh.getEmpresaId());
        assertTrue(passwordEncoder.matches("SenhaTesteSegura!2026", rh.getSenha()));
    }
}
