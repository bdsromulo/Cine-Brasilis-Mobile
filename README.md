# CineBrasilis Mobile — Catálogo, Curadoria e Indicação de Cinema Nacional

Aplicativo Android desenvolvido para a disciplina de **Programação em Dispositivos Móveis** (UTFPR), implementando integralmente a proposta submetida (**11 Casos de Uso — UC1 a UC11**, **3 Atores**, arquitetura **MVC** em pacotes e persistência **SQLite local** com catálogo real de **17.206 filmes brasileiros**).

---

## 1. Contas de Demonstração (Pré-carregadas no SQLite)

Na tela de login (`LoginActivity`), você pode criar uma nova conta ou utilizar os botões de acesso rápido para testar imediatamente os 3 perfis de atores:

| Perfil (Ator) | E-mail | Senha | O que testar |
| :--- | :--- | :--- | :--- |
| **Usuário (A3)** | `usuario@cinebrasilis.com.br` | `123456` | Catálogo paginado (UC3), Detalhes/Trailer (UC4), Estante pessoal *Quero ver* / *Já vi* (UC5), Indicação por chacoalho (UC6), Foto de perfil via Câmera (UC2), Denunciar review (UC10) e Solicitar perfil de curador (UC7). |
| **Curador (A2)** | `curador@cinebrasilis.com.br` | `123456` | Todas as funções de Usuário + Criar/Editar/Ordenar/Publicar listas temáticas (UC8) e Publicar/Editar/Excluir reviews com nota (UC9). |
| **Administrador (A1)** | `admin@cinebrasilis.com.br` | `123456` | Avaliar solicitações de curadoria pendentes (UC11), Ativar/Desativar contas de usuários (UC11) e Moderar reviews denunciadas (UC10). |

---

## 2. Arquitetura MVC e Estrutura de Pacotes (`br.com.cinebrasilis`)

- **`modelo/`**: Entidades POJO `Serializable` (`Usuario`, `Filme`, `ItemEstante`, `ListaCuradoria`, `ItemLista`, `Review`, `SolicitacaoCurador`, `Indicacao`, `PendenciaSync`).
- **`dao/`**: Camada de persistência local SQLite (`BancoHelper`, `UsuarioDAO`, `FilmeDAO`, `EstanteDAO`, `ListaDAO`, `ReviewDAO`, `SolicitacaoDAO`, `IndicacaoDAO`, `PendenciaDAO`).
- **`activity/`**: Camada de controle e interface (`LoginActivity`, `CadastroActivity`, `PerfilActivity`, `CatalogoActivity`, `ListaActivity`, `FilmeActivity`, `EstanteActivity`, `IndicacaoActivity`, `SolicitacaoCuradorActivity`, `MinhasListasActivity`, `ListaFormActivity`, `ReviewFormActivity`, `ModeracaoActivity`, `AdminActivity`).
- **`adapter/`**: Adaptadores customizados estendendo `BaseAdapter` (`FilmeAdapter`, `ListaCuradoriaAdapter`, `ItemListaAdapter`, `EstanteAdapter`, `ReviewAdapter`, `ModeracaoAdapter`, `SolicitacaoAdapter`, `UsuarioAdminAdapter`).
- **`helper/`**: Helpers de manipulação e validação de formulários (`CadastroHelper`, `PerfilHelper`, `ReviewFormHelper`).
- **`seguranca/`**: Hash SHA-256 de senhas (`HashUtil`) e sessão persistente em `SharedPreferences` (`SessaoManager`).
- **`sensor/`**: Leitura física do acelerômetro (`ShakeDetector`: 2 picos $> 2{,}7\,\text{g}$ em $500\,\text{ms}$, intervalo mínimo de $1{,}5\,\text{s}$) e retorno tátil (`VibracaoHelper`).
- **`recomendacao/`**: Sorteio ponderado (`MotorIndicacao`).
- **`sync/`**: Cache local de pôsteres (`PosterLoader`) e fila de sincronização (`SincronizadorManager`).

---

## 3. Como Abrir e Executar no Android Studio

1. Instale o **Android Studio** (`https://developer.android.com/studio`) com a opção *Standard* (que já instala o JDK, Android SDK e Emulador Android).
2. No Android Studio, clique em **Open** e selecione a pasta `Cine-Brasilis-Mobile`.
3. Aguarde a sincronização automática do Gradle (*Gradle Sync*).
4. Conecte seu celular Android via USB (com *Depuração USB* ativada) **ou** inicie um emulador pelo *Device Manager* e clique em **Run (▶)**.
   - **Dica no Emulador**: Para simular o chacoalho do acelerômetro no UC6 sem celular físico, clique nos três pontinhos (`...`) da barra lateral do emulador $\rightarrow$ **Virtual Sensors** $\rightarrow$ **Move** e movimente o controle *X/Y/Z* rapidamente (ou utilize o botão alternativo **Sortear** na tela).

---

## 4. Servidor MySQL Local (armazenamento externo)

O aplicativo funciona sem servidor, usando só o SQLite. Para ativar o armazenamento externo e a sincronização, suba um MySQL no computador em que o aplicativo for executado.

1. Instale o **Docker Desktop** e deixe-o aberto.
2. Na pasta do projeto, suba o servidor com o comando abaixo.

   ```powershell
   docker compose up -d
   ```

3. Copie as três linhas `mysql.*` de `local.properties.example` para o `local.properties`. O Android Studio cria esse arquivo com o `sdk.dir` ao abrir o projeto.
4. Execute o aplicativo e faça login. Na primeira sincronização ele cria as tabelas e publica as contas de demonstração no servidor.

O endereço `10.0.2.2` serve para o emulador, que enxerga o computador por ele. Em um celular físico na mesma rede Wi-Fi, troque `10.0.2.2` pelo IP do computador (comando `ipconfig`) e libere a porta 3306 no Firewall do Windows.

Para conferir os dados gravados no servidor, use o comando abaixo.

```powershell
docker exec -it cinebrasilis-mysql mysql -ucinebrasilis -pcinebrasilis cinebrasilis -e "SELECT email, perfil, situacao FROM usuarios;"
```

Para desligar o servidor, use `docker compose down`. Os dados ficam guardados no volume `cinebrasilis-dados`, e `docker compose down -v` apaga tudo.
