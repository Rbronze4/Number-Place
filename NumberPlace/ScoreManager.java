import javax.swing.JOptionPane;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Objects;

/**
 * スコアを管理するクラス
 * 
 * @author M.Murata, ChatGPT5
 */
public class ScoreManager {

    /** 
     * スコア1件を表すデータ
     */
    public static class ScoreRec {

        /** 記録日時（ローカル, "yyyy-MM-dd HH:mm:ss"） */
        public final String date;

        /** 記録秒数（経過時間の秒） */
        public final long seconds;

        /**
         * 新しいスコアレコードを作成
         * @param date      日時文字列
         * @param seconds   経過秒
         */
        public ScoreRec(String date, long seconds) { 
            this.date = date; 
            this.seconds = seconds; 
        }
    }


    /** 保存先のCVSのパス */
    private final Path csvPath;


    /**
     * 指定されたファイルにスコアを保存する
     * @param fileName  保存先CSVのパス
     */
    public ScoreManager(String fileName) { 
        this.csvPath = Path.of(fileName); 
    }

    /**
     * 現在のローカル日時と指定の秒数を1行としてCVSに追記する
     * @param seconds   記録する経過秒
     * @return          追記したスコアレコード / 例外
     */
    public ScoreRec append(long seconds) {
        //現在のローカル日時を整形してdateに入れる
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        try {
            boolean newFile = !Files.exists(csvPath);                       //保存先CSVが存在しないかをチェック
            try (FileWriter fw = new FileWriter(csvPath.toFile(), true)) {  //追記モードでファイルを開く（falseは上書き）
                //CSVが存在しない場合は先頭にヘッダ行を書く
                if (newFile) {
                    fw.write("date,seconds" + System.lineSeparator());
                }
                fw.write(date + "," + seconds + "");
            }
        } catch (IOException ex) { 
            ex.printStackTrace();                                           //エラーが出たらスタックトレースを標準エラー出力にする
        }
        
        return new ScoreRec(date, seconds);
    }

    /**
     * CSVファイルから全スコアを読み込む
     * @return  読み込んだスコアのリスト
     */
    public java.util.List<ScoreRec> readAll() {
        java.util.List<ScoreRec> list = new ArrayList<>();

        //CSVファイルがなければ空リストを返す
        if (!Files.exists(csvPath)) {
            return list;
        }

        //全リストをファイルから読み込む
        try (BufferedReader br = new BufferedReader(new FileReader(csvPath.toFile()))) {
            String line = br.readLine();                        //ヘッダを読み捨てる

            //2行目以降を一行ずつ読むループ
            while ((line = br.readLine()) != null) {
                String[] sp = line.split(",");
                //最低でも2列ある行だけを処理
                if (sp.length >= 2) {
                    String date = sp[0].trim();
                    long sec = Long.parseLong(sp[1].trim());
                    list.add(new ScoreRec(date, sec));
                }
            }
        } catch (Exception e) { 
            e.printStackTrace();                                //例外はすべて補足してスタックトレース出力
        }

        //読み込んだ全スコアを返す
        return list;
    }

    /**
     * スコア一覧を経過秒数の昇順にソートし、TOP10のHTMLテーブルを作成する
     * @param current   今回のスコア
     * @param all       全スコアのリスト
     * @param outHtml   出力先
     * @return          今回のスコアの順位（TOP10の場合）
     */
    public int buildTop10Html(ScoreRec current, java.util.List<ScoreRec> all, StringBuilder outHtml) {
        //秒数の小さい順に並び替えて先頭から10件を出力
        all.sort(Comparator.comparingLong(s -> s.seconds));     
        java.util.List<ScoreRec> top = all.size() > 10 ? new ArrayList<>(all.subList(0,10)) : new ArrayList<>(all);

        //今回のスコアの順位を探す
        int rank = -1;
        for (int i = 0; i < all.size(); i++) {
            ScoreRec s = all.get(i);
            if (s.seconds == current.seconds && Objects.equals(s.date, current.date)) { 
                rank = i+1; 
                break; 
            }
        }

        //ヘッダと見出し作成
        outHtml.append("<html>");
        outHtml.append("<h2>クリア！</h2>");
        outHtml.append("<p>今回のタイム：<b>").append(current.seconds).append(" 秒</b></p>");
        outHtml.append("<table border='1' cellspacing='0' cellpadding='4'>");
        outHtml.append("<tr><th>順位</th><th>秒</th><th>日時</th></tr>");

        //TOP10行の出力
        for (int i = 0; i < top.size(); i++) {
            ScoreRec s = top.get(i);
            boolean isCurrent = (s.seconds == current.seconds && Objects.equals(s.date, current.date));
            outHtml.append("<tr>");
            if (isCurrent) {
                outHtml.append("<td><b>★ ").append(i+1).append("</b></td>");
                outHtml.append("<td><b>").append(s.seconds).append("</b></td>");
                outHtml.append("<td><b>").append(s.date).append("</b></td>");
            } else {
                outHtml.append("<td>").append(i+1).append("</td>");
                outHtml.append("<td>").append(s.seconds).append("</td>");
                outHtml.append("<td>").append(s.date).append("</td>");
            }
            outHtml.append("</tr>");
        }

        //フッタと順位表示
        outHtml.append("</table>");
        if (rank != -1) {
            outHtml.append("<p>あなたの順位：<b>").append(rank).append(" 位</b></p>");
        } else {
            outHtml.append("<p>あなたの順位：圏外（TOP10外）</p>");
        }
        outHtml.append("</html>");

        //今回のスコア順位を返す
        return rank;
    }

    /**
     * 全スコアを読み込んでTOP10ランキングをHTMLとして生成し、ダイアログとして表示する
     * @param parent    親コンポーネント
     * @param current   今回のスコア
     */
    public void showRankingDialog(java.awt.Component parent, ScoreRec current) {
        java.util.List<ScoreRec> all = readAll();   //CSVから全スコアを読み込む
        StringBuilder sb = new StringBuilder();     //これから作るHTML文字列
        buildTop10Html(current, all, sb);           //HTMLテーブルを作成する
        //出来上がったHTMLをダイアログとして表示
        JOptionPane.showMessageDialog(parent, sb.toString(), "スコアランキング", JOptionPane.INFORMATION_MESSAGE);
    }
}