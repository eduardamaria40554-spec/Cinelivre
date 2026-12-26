package br.com.cinelivre;
final class Anime {
    static final String[] names={"Todos os animes","Dublado","Legendado","Aventura","Ação","Artes marciais","Comédia","Drama","Escolar","Esporte","Fantasia","Ficção científica","Histórico","Jogo","Magia","Mecha","Militar","Mistério","Musical","Romance","Samurai","Seinen","Shoujo","Shounen","Slice of life","Sobrenatural","Superpoderes","Suspense","Terror"};
    static final String[] path={"","dublado","legendado","aventura","acao","artes-marciais","comedia","drama","escolar","esporte","fantasia","ficcao-cientifica","historico","jogo","magia","mecha","militar","misterio","musical","romance","samurai","seinen","shoujo","shounen","slice-of-life","sobrenatural","super-poderes","suspense","terror"};
    static String page(int genre){return SiteCatalog.ANIME+(genre==0?"anime/":"genero/"+path[genre]+"/");}
}