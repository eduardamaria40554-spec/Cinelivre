package br.com.cinelivre;
final class Genres {
    static final String[] names={"Todos os gêneros","Aventura","Ação","Animação","Comédia","Crime","Documentário","Drama","Família","Fantasia","Faroeste","Ficção Científica","Guerra","História","Mistério","Música","Romance","Terror","Suspense"};
    static String page(String tab,int index){
        if("Séries".equals(tab))return SiteCatalog.SERIES;
        return "Filmes".equals(tab)||index>0?SiteCatalog.MOVIES:SiteCatalog.HOME;
    }
    static boolean matches(String tab,String url,String year,String filter){
        if("Filmes".equals(tab)&&SiteCatalog.series(url))return false;
        if("Séries".equals(tab)&&!SiteCatalog.series(url))return false;
        return filter.isEmpty()||filter.equals(year);
    }
}
