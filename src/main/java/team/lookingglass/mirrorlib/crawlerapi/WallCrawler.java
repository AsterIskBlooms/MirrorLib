package team.lookingglass.mirrorlib.crawlerapi;

public interface WallCrawler {
   WallCrawlerBody wallCrawlerBody();

   WallCrawlerPose wallCrawlerPose();

   default boolean wallCrawlerFacesLook() {
      return false;
   }
}
