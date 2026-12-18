# CineLivre 1.1
Android 8+; catálogo, pesquisa, favoritos, histórico, retomada e player Android nativo. Adicione apenas fontes autorizadas. Não integra GoFilmes.

## Importação
Em + Fonte > Importar URL de catálogo ou vídeo, cole um URL HTTPS de JSON, M3U, HLS/M3U8 ou MP4. O importador limita redirecionamentos, tamanho a 4 MB, e até 1000 itens por catálogo. JSON aceita array ou objetos com items/catalog/videos/results. Cada item tem title, url e opcionalmente kind (Filme ou Série), series, season, episode, description e credit. Playlists HLS são tratadas como um único stream. Páginas HTML não são importadas. Não há extração de players de páginas web. A reprodução depende do suporte de codecs do dispositivo e disponibilidade das fontes.

## Compilação
Actions > Gerar APK. O fluxo executa testes unitários, compila e verifica a assinatura do APK. Baixe o artefato CineLivre-APK. Uma nova assinatura de depuração pode exigir desinstalar a versão anterior.
