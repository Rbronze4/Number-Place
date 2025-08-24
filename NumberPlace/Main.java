import javax.swing.SwingUtilities;

/**
 * ナンプレゲーム
 * アプリケーションのエントリーポイント
 * 
 * @author M.Murata, ChatGPT5
 */
public class Main extends Object {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }

}