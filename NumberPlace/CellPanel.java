import javax.swing.JPanel;
import javax.swing.border.MatteBorder;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;

/**
 * １セル描写とクリック処理を管理するクラス
 * 
 * @author M.Murata, ChatGPT5
 */
public class CellPanel extends JPanel {

    private final GridPanel grid;
    private final NumberPlaceBoard board;
    private final int row, col;
    private boolean selected = false;

    /**
     * セルを初期化してクリックでGridPanelを呼ぶ
     * @param grid  所属するグリッド
     * @param board 盤面モデル
     * @param r     行
     * @param c     列
     */
    public CellPanel(GridPanel grid, NumberPlaceBoard board, int r, int c) {
        //フィールドに保存
        this.grid = grid; 
        this.board = board; 
        this.row=r; 
        this.col=c;
        setOpaque(true);                                                    //コンポーネントを不透明にする
        setBackground(Color.WHITE);                                         //セルの背景色を白に設定
        setBorder(makeCellBorder(r,c));                                     //セル枠を設定
        setFocusable(true);                                                 //フォーカス可能になるように設定
        //マウスクリックについてのロジックを共通管理
        addMouseListener(new java.awt.event.MouseAdapter(){
            @Override public void mousePressed(java.awt.event.MouseEvent e){ 
                grid.handleCellClick(row,col); 
            }
        });
    }

    /**
     * 太さ3pxの線で3×3ブロック境界を強調し、それ以外は1pxとするセル枠を生成する
     * @param r 行
     * @param c 列
     * @return  ブロック境界を反映したセル枠
     */
    private MatteBorder makeCellBorder(int r,int c){
        int t=(r%3==0)?3:1;
        int l=(c%3==0)?3:1;
        int b=(r%3==2)?3:1;
        int rt=(c%3==2)?3:1;
        return new MatteBorder(t,l,b,rt, Color.GRAY);
    }

    /**
     * セルの選択状態を設定する
     * @param s true: 選択
     */
    public void setSelected(boolean s){ 
        this.selected=s; 
    }

    /**
     * セルが選択状態かを返す
     * @return  true: 選択中 / false: 非選択
     */
    public boolean isSelected(){ 
        return selected; 
    }

    /**
     * セル内容を描画する
     * @param g グラフィックコンテキスト
     */
    @Override protected void paintComponent(Graphics g){
        super.paintComponent(g);                    //既定の描画を先に実行
        g.setColor(Color.WHITE);                    //背景白
        g.fillRect(0,0,getWidth(),getHeight());     //指定したセルに白を塗る
        // チェッカー風サブグリッド
        if (((row/3)+(col/3))%2==1){ 
            g.setColor(new Color(248,248,248)); 
            g.fillRect(0,0,getWidth(),getHeight()); 
        }

        // 一致ハイライト（確定セルのみ）
        Integer hd = grid.getHighlightDigit();
        if (hd != null) {
            boolean match=false;
            //最初に埋まっているマスであり、ユーザー確定値が入っていてhdと等しいならtrue
            if (board.isGiven(row,col) && board.puzzle()[row][col]==hd) {
                match=true;
            }
            //盤面の値がnullでなくその数字がhdと等しいならtrue
            Integer uv = board.user()[row][col];
            if (uv!=null && uv==hd) {
                match=true;
            }
            //一致したらセル全体を黄色で塗る
            if (match){ 
                g.setColor(new Color(255,245,180)); 
                g.fillRect(0,0,getWidth(),getHeight()); 
            }
        }

        //選択中の時、上からモード別の淡色で塗る
        if (selected){
            java.awt.Color sel =
                grid.isMemoMode() ? new java.awt.Color(225,250,225) : new java.awt.Color(220,235,255);
            g.setColor(sel);
            g.fillRect(0,0,getWidth(),getHeight());
        }
        
        //値の描写
        Integer v = board.user()[row][col];
        //確定値が入っている場合
        if (v != null && v != 0) {
            g.setColor(board.isGiven(row,col) ? new Color(40,40,40) : new Color(20,70,160));
            g.setFont(getFont().deriveFont(java.awt.Font.BOLD, 28f));
            String s = String.valueOf(v);
            FontMetrics fm = g.getFontMetrics();
            int x = (getWidth()-fm.stringWidth(s))/2;
            int y = (getHeight()+fm.getAscent()-fm.getDescent())/2;
            g.drawString(s, x, y);
        //確定値がなくメモがある場合セル内を3×3に分割して小さな数字を描く
        } else if (!board.notes()[row][col].isEmpty()) {
            g.setColor(new Color(100,100,100));
            g.setFont(getFont().deriveFont(java.awt.Font.PLAIN, 12f));
            for (int n=1;n<=9;n++) {
                int rr=(n-1)/3, cc=(n-1)%3;
                String s = board.notes()[row][col].contains(n) ? String.valueOf(n) : "";
                FontMetrics fm = g.getFontMetrics();
                int cellW=getWidth()/3, cellH=getHeight()/3;
                int cx = cc*cellW + (cellW - fm.stringWidth(s))/2;
                int cy = rr*cellH + (cellH + fm.getAscent()-fm.getDescent())/2 - 2;
                g.drawString(s, cx, cy);
            }
        }
    }

}