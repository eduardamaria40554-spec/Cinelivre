package br.com.cinelivre;
final class Genres {
    static final String[] names={"Todos os gêneros","Aventura","Ação","Animação","Comédia","Crime","Documentário","Drama","Família","Fantasia","Faroeste","Ficção científica","Guerra","História","Mistério","Música","Romance","Terror","Thriller","Lançamentos","Ação e aventura","Cinema TV","Infantil","Notícias","Reality","Ficção e fantasia","Novela","Talk show","Guerra e política"};
    static final String[] slugs={"","aventura","acao","animacao","comedia","crime","documentario","drama","familia","fantasia","faroeste","ficcao-cientifica","guerra","historia","misterio","musica","romance","terror","thriller","lancamentos","action-adventure","cinema-tv","kids","news","reality","sci-fi-fantasy","soap","talk","war-politics"};
    static String page(String tab,int index){
        boolean series="Séries".equals(tab);
        if(index==0)return series?SiteCatalog.SERIES:"Filmes".equals(tab)?SiteCatalog.MOVIES:SiteCatalog.HOME;
        String slug=slugs[index];
        if(series){
            if(index==1||index==2)slug="action-adventure";
            if(index==9||index==11)slug="sci-fi-fantasy";
            if(index==12)slug="war-politics";
        }
        return SiteCatalog.HOME+"category/"+slug+"/";
    }
    static boolean matches(String tab,String url,String year,String filter){
        if("Filmes".equals(tab)&&SiteCatalog.series(url))return false;
        if("Séries".equals(tab)&&!SiteCatalog.series(url))return false;
        return filter.isEmpty()||filter.equals(year);
    }
}
