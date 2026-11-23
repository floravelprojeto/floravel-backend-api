package br.com.floravel.floravel.modules.mae.service;

import br.com.floravel.floravel.modules.mae.model.Mae;
import br.com.floravel.floravel.modules.mae.model.ResponsavelLegal;
import br.com.floravel.floravel.modules.mae.repository.MaeRepository;
import br.com.floravel.floravel.modules.mae.repository.ResponsavelLegalRepository;

import br.com.floravel.floravel.shared.exception.RegraDeNegocioException;
import br.com.floravel.floravel.modules.auth.service.AuthService;
import br.com.floravel.floravel.modules.mae.dto.AtualizacaoMaeRequestDTO;
import br.com.floravel.floravel.modules.mae.dto.CadastroMaeRequestDTO;
import br.com.floravel.floravel.modules.mae.dto.MaeResponseDTO;
import br.com.floravel.floravel.modules.mae.dto.SinalizacaoMenorRequestDTO;
import br.com.floravel.floravel.modules.mae.exception.CpfJaCadastradoException;
import br.com.floravel.floravel.modules.mae.exception.EmailJaCadastradoException;
import br.com.floravel.floravel.modules.mae.exception.MaeNaoEncontradaException;
import br.com.floravel.floravel.modules.usuario.model.TipoPerfil;
import br.com.floravel.floravel.modules.usuario.model.Usuario;
import br.com.floravel.floravel.modules.usuario.repository.UsuarioRepository;
import br.com.floravel.floravel.shared.util.CpfUtil;
import br.com.floravel.floravel.modules.validacaogoverno.service.ValidacaoGovernoService;
import br.com.floravel.floravel.modules.validacaogoverno.dto.GovernoValidacaoRequestDTO;
import br.com.floravel.floravel.modules.validacaogoverno.dto.GovernoValidacaoResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MaeService {

    private static final int IDADE_MINIMA_ABSOLUTA = 13;
    private static final int IDADE_MAXIMA_MATERNA = 80;
    private static final int IDADE_MAIORIDADE = 18;

    private final MaeRepository maeRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final ResponsavelLegalRepository responsavelLegalRepository;
    private final ValidacaoGovernoService validacaoGovernoService;

    @Value("${floravel.security.encryption-key:}")
    private String encryptionKey;

    @Transactional
    public MaeResponseDTO cadastrarMae(CadastroMaeRequestDTO dto) {
        String emailNormalizado = dto.getEmail().trim().toLowerCase();

        // Regra de Negócio: E-mail único na plataforma
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new EmailJaCadastradoException(emailNormalizado);
        }

        LocalDate dataNascimentoEfetiva = dto.getDataNascimento();
        String cpfMascarado = null;
        String cpfHash = null;
        boolean identidadeVerificadaGov = false;

        // Integração com Validação Governamental (Receita Federal / Serpro / Gov.br) quando CPF é informado
        if (dto.getCpf() != null && !dto.getCpf().isBlank()) {
            cpfHash = CpfUtil.gerarHashUnico(dto.getCpf(), encryptionKey);
            if (cpfHash != null && maeRepository.existsByCpfHash(cpfHash)) {
                throw new CpfJaCadastradoException();
            }
            GovernoValidacaoResponseDTO govResp = validacaoGovernoService.validarIdentidade(
                    GovernoValidacaoRequestDTO.builder()
                            .cpf(dto.getCpf())
                            .dataNascimentoInformada(dto.getDataNascimento())
                            .nomeInformado(dto.getNome())
                            .build()
            );

            if (!govResp.isCpfValido() || !govResp.isAprovadoParaCadastroMae()) {
                throw new RegraDeNegocioException(govResp.getMensagemClinicaEtica());
            }

            if (govResp.getDadosCidadao() != null && govResp.getDadosCidadao().getDataNascimentoOficial() != null) {
                dataNascimentoEfetiva = govResp.getDadosCidadao().getDataNascimentoOficial();
            }
            cpfMascarado = CpfUtil.mascararLgpd(dto.getCpf());
            identidadeVerificadaGov = true;
        }

        // Regra de Negócio: Validação de faixa etária biológica compatível caso data informada
        validarDataNascimento(dataNascimentoEfetiva);

        String statusSalvaguarda = "REGULAR";

        // Regra de Negócio: Mães menores de idade (13 a 17 anos) exigem consentimento do responsável legal
        if (dataNascimentoEfetiva != null) {
            int idade = Period.between(dataNascimentoEfetiva, LocalDate.now()).getYears();
            if (idade < IDADE_MAIORIDADE) {
                if (dto.getResponsavel() == null
                        || dto.getResponsavel().getNome() == null || dto.getResponsavel().getNome().isBlank()
                        || dto.getResponsavel().getCpf() == null || dto.getResponsavel().getCpf().isBlank()
                        || dto.getResponsavel().getParentesco() == null || dto.getResponsavel().getParentesco().isBlank()
                        || dto.getResponsavel().getTelefone() == null || dto.getResponsavel().getTelefone().isBlank()) {
                    throw new RegraDeNegocioException("Para mães menores de 18 anos, é obrigatório informar os dados do responsável legal com consentimento.");
                }
                statusSalvaguarda = "RESPONSAVEL_VALIDADO";
            }
        }

        Usuario usuario = Usuario.builder()
                .nome(dto.getNome().trim())
                .email(emailNormalizado)
                .senha(passwordEncoder.encode(dto.getSenha()))
                .telefone(dto.getTelefone() != null ? dto.getTelefone().trim() : null)
                .fotoUrl(dto.getFotoUrl() != null ? dto.getFotoUrl().trim() : null)
                .cidade(dto.getCidade() != null ? dto.getCidade().trim() : null)
                .estado(dto.getEstado() != null ? dto.getEstado().trim() : null)
                .tipoPerfil(TipoPerfil.MAE)
                .build();

        Mae mae = Mae.builder()
                .usuario(usuario)
                .dataNascimento(dataNascimentoEfetiva)
                .cpfMascarado(cpfMascarado)
                .cpfHash(cpfHash)
                .identidadeVerificadaGov(identidadeVerificadaGov)
                .menorIdadeSinalizadaClinico(false)
                .statusSalvaguarda(statusSalvaguarda)
                .build();

        Mae maeSalva = maeRepository.save(mae);

        // Se a mãe for menor de idade, persiste o responsável legal na tabela desacoplada
        if (dataNascimentoEfetiva != null) {
            int idade = Period.between(dataNascimentoEfetiva, LocalDate.now()).getYears();
            if (idade < IDADE_MAIORIDADE && dto.getResponsavel() != null) {
                ResponsavelLegal responsavel = ResponsavelLegal.builder()
                        .mae(maeSalva)
                        .nome(dto.getResponsavel().getNome().trim())
                        .cpf(dto.getResponsavel().getCpf().trim())
                        .parentesco(dto.getResponsavel().getParentesco().trim())
                        .telefone(dto.getResponsavel().getTelefone().trim())
                        .email(dto.getResponsavel().getEmail() != null && !dto.getResponsavel().getEmail().isBlank()
                                ? dto.getResponsavel().getEmail().trim().toLowerCase() : null)
                        .consentimentoAceito(dto.getResponsavel().getConsentimentoAceito() != null
                                ? dto.getResponsavel().getConsentimentoAceito() : true)
                        .build();
                responsavelLegalRepository.save(responsavel);
            }
        }

        // Dispara geração e envio do código de 6 dígitos para o e-mail cadastrado
        authService.gerarEEnviarCodigoConfirmacao(maeSalva.getUsuario());

        return MaeResponseDTO.fromEntity(maeSalva);
    }

    @Transactional(readOnly = true)
    public List<MaeResponseDTO> listarTodas() {
        return maeRepository.findAll()
                .stream()
                .map(MaeResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public MaeResponseDTO buscarPorId(String id) {
        Mae mae = maeRepository.findById(id)
                .orElseThrow(() -> MaeNaoEncontradaException.porId(id));
        return MaeResponseDTO.fromEntity(mae);
    }

    @Transactional(readOnly = true)
    public MaeResponseDTO buscarPorEmail(String email) {
        String emailNormalizado = email.trim().toLowerCase();
        Mae mae = maeRepository.findByUsuarioEmail(emailNormalizado)
                .orElseThrow(() -> MaeNaoEncontradaException.porEmail(emailNormalizado));
        return MaeResponseDTO.fromEntity(mae);
    }

    @Transactional
    public MaeResponseDTO atualizarMae(String id, AtualizacaoMaeRequestDTO dto) {
        Mae mae = maeRepository.findById(id)
                .orElseThrow(() -> MaeNaoEncontradaException.porId(id));

        Usuario usuario = mae.getUsuario();

        if (dto.getNome() != null && !dto.getNome().isBlank()) {
            usuario.setNome(dto.getNome().trim());
        }
        if (dto.getTelefone() != null) {
            usuario.setTelefone(dto.getTelefone().trim());
        }
        if (dto.getFotoUrl() != null) {
            usuario.setFotoUrl(dto.getFotoUrl().trim());
        }
        if (dto.getCidade() != null) {
            usuario.setCidade(dto.getCidade().trim());
        }
        if (dto.getEstado() != null) {
            usuario.setEstado(dto.getEstado().trim());
        }
        if (dto.getDataNascimento() != null) {
            validarDataNascimento(dto.getDataNascimento());
            mae.setDataNascimento(dto.getDataNascimento());
        }

        Mae maeAtualizada = maeRepository.save(mae);
        return MaeResponseDTO.fromEntity(maeAtualizada);
    }

    @Transactional
    public MaeResponseDTO sinalizarMenorClinico(String id, SinalizacaoMenorRequestDTO dto) {
        Mae mae = maeRepository.findById(id)
                .orElseThrow(() -> MaeNaoEncontradaException.porId(id));

        mae.setMenorIdadeSinalizadaClinico(true);
        mae.setStatusSalvaguarda("AGUARDANDO_RESPONSAVEL_ECA");

        if (dto != null
                && dto.getResponsavelNome() != null && !dto.getResponsavelNome().isBlank()
                && dto.getResponsavelTelefone() != null && !dto.getResponsavelTelefone().isBlank()) {
            ResponsavelLegal responsavel = responsavelLegalRepository.findByMaeId(id)
                    .orElse(ResponsavelLegal.builder().mae(mae).cpf("000.000.000-00").consentimentoAceito(false).build());
            responsavel.setNome(dto.getResponsavelNome().trim());
            responsavel.setTelefone(dto.getResponsavelTelefone().trim());
            responsavel.setParentesco(
                    dto.getResponsavelParentesco() != null && !dto.getResponsavelParentesco().isBlank()
                            ? dto.getResponsavelParentesco().trim() : "Responsável Legal"
            );
            responsavelLegalRepository.save(responsavel);
        }

        Mae maeSalva = maeRepository.save(mae);
        return MaeResponseDTO.fromEntity(maeSalva);
    }

    @Transactional
    public void excluirMae(String id) {
        Mae mae = maeRepository.findById(id)
                .orElseThrow(() -> MaeNaoEncontradaException.porId(id));
        responsavelLegalRepository.findByMaeId(id).ifPresent(responsavelLegalRepository::delete);
        maeRepository.delete(mae);
    }

    private void validarDataNascimento(LocalDate dataNascimento) {
        if (dataNascimento == null) return;

        LocalDate hoje = LocalDate.now();
        if (dataNascimento.isAfter(hoje)) {
            throw new RegraDeNegocioException("A data de nascimento não pode ser futura.");
        }

        int idade = Period.between(dataNascimento, hoje).getYears();
        if (idade < IDADE_MINIMA_ABSOLUTA) {
            throw new RegraDeNegocioException("Data de nascimento inválida: idade incompatível para cadastro materno (mínimo de 13 anos).");
        }
        if (idade > IDADE_MAXIMA_MATERNA) {
            throw new RegraDeNegocioException("Data de nascimento inválida: idade incompatível para cadastro materno (máximo de 80 anos).");
        }
    }
}
