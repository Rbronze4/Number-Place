import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.Point;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * ９×９パネルのUI部分を管理するクラス
 * 
 * @author M.Murata, ChatGPT5
 */
public class GridPanel extends JPanel {

    /** NampureBoard */
    private final NumberPlaceBoard board;

    /** CellPanelを収容する二次元配列 */
    private final CellPanel[][] cells = new CellPanel[NumberPlaceBoard.SIZE][NumberPlaceBoard.SIZE];

    /** 
     * 連続選択状態かを判定する
     * true: 連続選択状態 
     */
    private boolean multiSelecting = false;

    /** 選択されたセルの座標 */
    private final Set<Point> selected = new LinkedHashSet<>();

    /** ハイライトする数字 */
    private Integer highlightDigit = null;

    /** 
     * 入力モードを判定する属性
     * true: メモモード / false: 入力モード
     */
    private boolean memoMode = false;


    /**
     * グリッドを初期化し、9×9のパネルを生成して配置する
     * @param board 盤面・ユーザ入力・メモへの参照
     */
    public GridPanel(NumberPlaceBoard board) {
        super(new java.awt.GridLayout(NumberPlaceBoard.SIZE, NumberPlaceBoard.SIZE));   //JPanelのコンストラクタを呼び均一サイズのマスがSIZE×SIZEで並ぶようにする
        this.board = board;                                                     //渡された盤面モデルをフィールドに保持
        setPreferredSize(new Dimension(540, 540));                              //パネルの推奨サイズを設定
        //各セルを生成・追加
        for (int r=0;r<NumberPlaceBoard.SIZE;r++) {
            for (int c=0;c<NumberPlaceBoard.SIZE;c++) {
                cells[r][c] = new CellPanel(this, board, r, c);
                add(cells[r][c]);
            }
        }
    }

    /**
     * セルがクリックされたときの選択処理
     * @param r 行
     * @param c 列
     */
    void handleCellClick(int r,int c) {
        //最初から埋まっているマスの場合は入っている数字をハイライト対象に設定して終了
        if (board.isGiven(r,c)) { 
            setHighlightDigit(board.puzzle()[r][c]); 
            return; 
        }

        //複数選択モード
        if (multiSelecting) {
            Point p = new Point(r,c);
            if (selected.contains(p)) {
                selected.remove(p); 
            } else {
                selected.add(p);                            //selectedに追加
            }
            cells[r][c].setSelected(selected.contains(p));  
            repaint();                                      //描画更新
        //単一選択モード
        } else {
            clearSelection();                               //ほかの選択を全解除
            cells[r][c].setSelected(true);                  //今クリックしたセルを選択状態にする
            selected.add(new Point(r,c));                   //selectedに追加
            Integer v = board.user()[r][c];
            //セルに確定値があればその数字をハイライト
            if (v != null && v != 0) {
                setHighlightDigit(v); 
            //なければハイライトを解除
            } else {
                clearHighlight();
            }
            repaint();                                      //描画更新
        }
    }

    /**
     * 複数選択モードを切り替える
     * @param on    true: 複数選択ON  false: OFF
     */
    public void setMultiSelecting(boolean on) { 
        this.multiSelecting = on;
        //単一選択モードであればすべてのセルの選択状態を解除する 
        if (!on) {
            clearSelection();
        } 
    }

    /**
     * 複数選択モードかを返す
     * @return  true: 複数選択モード
     */
    public boolean isMultiSelecting(){ 
        return multiSelecting; 
    }

    /**
     * 全てのセルの選択状態を解除する
     * 内部の選択集合をクリアし、再描写する
     */
    public void clearSelection() {
        //すべての選択状態をfalseにする
        for (int r=0;r<NumberPlaceBoard.SIZE;r++) {
            for (int c=0;c<NumberPlaceBoard.SIZE;c++) {
                cells[r][c].setSelected(false);
            }
        }

        selected.clear();                               //選択集合をクリアにする
        repaint();                                      //描画更新
    }

    /**
     * 現在選択されているセル座標のコピーを返す
     * @return
     */
    public Set<Point> getSelectedCells() { 
        return new LinkedHashSet<>(selected); 
    }

    /**
     * 単一選択されているセルを返す
     * @return
     */
    public Point getSingleSelection() {
        //連続選択状態のときselectedにただ1つ入っているときを除いてnullを返す
        if (multiSelecting) {
            return (selected.size()==1)?selected.iterator().next():null;
        }

        //盤面から選択状態のセルを探す
        for (int r=0;r<NumberPlaceBoard.SIZE;r++) {
            for (int c=0;c<NumberPlaceBoard.SIZE;c++) {
                if (cells[r][c].isSelected()) {
                    return new Point(r,c);
                }
            }
        }

        //それ以外はnullで返す
        return null;
    }

    /**
     * ハイライト対象の数字を設定し再描画する
     * @param d ハイライトする数字1~9 / nullを渡すと解除
     */
    public void setHighlightDigit(Integer d){ 
        this.highlightDigit = d; 
        repaint(); 
    }

    /**
     * 現在のハイライト対象の数字を返す
     * @return  1~9 / ハイライト無しならnull
     */
    public Integer getHighlightDigit(){ 
        return highlightDigit; 
    }

    /**
     * ハイライトを解除して再描画する
     */
    public void clearHighlight(){ 
        this.highlightDigit = null; 
        repaint(); 
    }

    /**
     * 全セルに対して再描画要求を出す
     */
    public void refreshAll(){ 
        for (int r=0;r<NumberPlaceBoard.SIZE;r++) {
            for (int c=0;c<NumberPlaceBoard.SIZE;c++) {
                cells[r][c].repaint(); 
            }
        }
    }

    /**
     * メモ入力モードON/OFFを設定して見た目を切り替える
     * @param on    true: メモモード
     */
    public void setMemoMode(boolean on) {
        this.memoMode = on;
        setBackground(on ? new java.awt.Color(248,255,248) : java.awt.Color.WHITE); //メモモード:緑 / 解答モード:白
        repaint();
    }

    /**
     * メモ入力モードかを返す
     * @return  true: メモモード / false: 解答モード
     */
    public boolean isMemoMode() { 
        return memoMode; 
    }

    /**
     * カーソルを一括変更する
     * @param cursor    適用するカーソル
     */
    public void applyCursor(java.awt.Cursor cursor) {
        setCursor(cursor);                                  //自身のカーソルを設定
        //セル上に同じカーソルを直接設定
        for (java.awt.Component comp : getComponents()) {
            comp.setCursor(cursor);
        }
    }
}