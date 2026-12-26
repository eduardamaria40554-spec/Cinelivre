# CineLivre 1.3

Aplicativo Android em português, para Android 8 ou superior. O aplicativo abre o catálogo do GoFilmes ao iniciar. Os cartões são lidos no aparelho, com título, capa e ano quando disponíveis. A consulta usa a pesquisa do site, e as listas de filmes e séries permitem carregar a próxima página conforme a navegação. O app guarda no aparelho os destaques recentes, os favoritos e o histórico de títulos abertos.

## Filtros

Escolha Filmes ou Séries e toque em Gêneros. Aventura usa a página de ação e aventura em Séries. Ano e busca dentro de um gênero usam os títulos carregados. Carregar mais acrescenta os resultados da próxima página. Limpar remove os filtros. Favoritos, histórico e lista ficam em Salvos.

O botão Ajuste oferece imagem completa ou zoom com recorte nas bordas. Para tela cheia com o mesmo zoom use o menu do app.

## Assistir

Toque em uma capa. Selecione o idioma ou a temporada e o episódio no player da página. O botão Página alterna entre o player e a página original. O menu oferece tela cheia e recarregamento. A disponibilidade e a reprodução dependem do site, do provedor de vídeo e da compatibilidade com o WebView. Não há download de vídeos, remoção de proteções ou transmissão por um servidor próprio. Use apenas conteúdo a que tenha acesso autorizado.

Se não for possível ler os cartões automaticamente, abra **+ Fonte → Abrir site no app** e toque em **Coletar** na página de listagem. O app tenta ler os cartões que a própria página exibiu. Se a página retornar um erro ou pedir autorização, respeite as condições de acesso do serviço.

## Listas pessoais

**+ Fonte → Importar endereço** aceita o endereço do site, links de obras do GoFilmes e fontes HTTPS de JSON, M3U, HLS/M3U8 ou MP4. As listas pessoais ficam em Minha lista. A posição é salva no player nativo para vídeos diretos quando a mídia permite avançar. No player do site a retomada depende do provedor.

O pacote desta versão é br.com.cinelivre.v13. Ele permite manter a versão 1.1 e seus dados no aparelho. Não há migração automática entre os dois apps. A compilação de teste do Actions gera uma assinatura de depuração por ambiente.

## Validação

O fluxo Gerar APK executa testes do importador, empacota o aplicativo e verifica a assinatura. Execuções manuais e commits com a marca [android-test] também instalam o APK em emulador Android 14, verificam a presença de cartões e do quadro do player quando o site responde e testam a reprodução de um clipe local, gerado com FFmpeg, dentro de um quadro de teste. O resultado de vídeo local é independente da disponibilidade do site.

O aplicativo usa jsoup (MIT), com análise local de HTML. O WebView não expõe interface JavaScript para código Android. A navegação principal é limitada a HTTPS no domínio configurado. Os players em outros domínios são carregados na própria página. A única permissão declarada no app é INTERNET.
