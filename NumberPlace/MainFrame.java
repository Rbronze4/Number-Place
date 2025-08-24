import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Point;
import java.awt.Toolkit;

/**
 * 画面本体を管理するクラス
 * 
 * @author M.Murata, ChatGPT5
 */
public class MainFrame extends JFrame {
    /** ライフ数 */
    private static final int MAX_MISTAKES = 5;

    /** ヒントを表示させるための連続ミス数  */
    private static final int CONSEC_HINT = 3;

    /** NampureBoard */
    private NumberPlaceBoard board;

    /** GridPanel */
    private GridPanel grid;

    /** Timer */
    private javax.swing.Timer uiTimer;

    /** 入力モードラベル */
    private JLabel statusLabel;

    /** スコア（経過時間）ラベル */
    private JLabel scoreLabel;

    /** ミス状況ラベル */
    private JLabel mistakesLabel;

    /** 1~9の数字ボタン */
    private final JButton[] digitButtons = new JButton[9];

    /** 入力モード切替ボタン */
    private JToggleButton memoToggle;

    /** 連続選択切替ボタン */
    private JToggleButton multiSelectToggle;

    /** 選択セルのメモ消去ボタン */
    private JButton clearMemoBtn;

    /** 新しい盤面を作るボタン */
    private JButton newGameBtn;

    /** 
     * 連続選択状態かを判定する属性
     * true: 連続選択状態
     */
    private boolean multiSelecting = false;

    /** 合計のミス回数 */
    private int totalMistakes = 0;

    /** 連続ミス回数 */
    private int consecutiveMistakes = 0;

    /** プレイを開始した瞬間の時刻 */
    private long startEpochMillis;

    /** csvを保存するファイル */
    private final ScoreManager scoreManager = new ScoreManager("sudoku_scores.csv");


    /**
     * コンストラクタ
     * ウィンドウとUIを初期化し、新しい盤面を生成してタイマーを開始
     */
    public MainFrame() {
        super("Nampure – 分割版 UI");                            //ウィンドウタイトルを設定
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);         //ウィンドウを閉じたらアプリ終了
        setLayout(new BorderLayout(10,10));                     //各領域の間に10pxの余白を開ける
        getContentPane().setBackground(new Color(245,246,248)); //背景色をグレーに設定

        // 盤面とグリッド設定
        board = new NumberPlaceBoard(45);
        grid = new GridPanel(board);
        grid.setBorder(new CompoundBorder(new EmptyBorder(10,10,10,10), new LineBorder(Color.DARK_GRAY, 2)));
        add(grid, BorderLayout.CENTER);

        // 右パネル設定
        add(buildRightPanel(), BorderLayout.EAST);

        // 下部バー（左を縦2段：上=ミス状況、下=モード説明／右=スコア）
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBorder(new EmptyBorder(0,10,10,10));

        // 下段：モード説明
        statusLabel = new JLabel("準備中…");
        statusLabel.setOpaque(true);
        statusLabel.setBackground(new Color(240,245,255));

        // 上段：ミス状況（常時表示）
        mistakesLabel = new JLabel();
        mistakesLabel.setOpaque(true);
        mistakesLabel.setBackground(new Color(255,245,245));

        // 右端：経過時間
        scoreLabel = new JLabel("スコア: -");

        JPanel westStack = new JPanel();
        westStack.setLayout(new BoxLayout(westStack, BoxLayout.Y_AXIS));
        westStack.setOpaque(false);
        westStack.add(mistakesLabel);
        westStack.add(Box.createVerticalStrut(2));
        westStack.add(statusLabel);

        bottom.add(westStack, BorderLayout.WEST);
        bottom.add(scoreLabel, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);

        // 起動後の初期化
        pack();                         //推奨サイズに合わせてコンポーネントをレイアウト
        setLocationRelativeTo(null);    //画面中央にウィンドウを配置
        startGameTimer();               //経過時間のUIを更新
        updateModeLabels();             //モード説明文や見た目を現在状態に反映
        refreshDigitButtons();          //数字ボタンの有効/無効を更新
        updateStatusMistake();          //ミス状態ラベルを初期表示
    }

    /**
     * 右側の操作パネルを構築する
     * @return  構築したパネル
     */
    private JPanel buildRightPanel() {
        //土台パネルの用意
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));                   //10pxの余白

        //数字入力
        JPanel digits = new JPanel(new java.awt.GridLayout(3,3,6,6));
        digits.setBorder(new javax.swing.border.TitledBorder("1〜9を入力"));
        for (int i=0;i<9;i++) {
            final int d = i+1;
            JButton b = new JButton(String.valueOf(d));
            b.setFocusable(false);
            b.setFont(b.getFont().deriveFont(java.awt.Font.BOLD, 20f));
            b.addActionListener(e -> onDigitPressed(d));
            digitButtons[i] = b;
            digits.add(b);
        }
        panel.add(digits);
        panel.add(Box.createVerticalStrut(10));                             //下に10pxの余白

        //入力モード
        JPanel modes = new JPanel(new java.awt.GridLayout(0,1,6,6));
        modes.setBorder(new javax.swing.border.TitledBorder("入力モード"));

        //入力モード切替
        memoToggle = new JToggleButton("メモモード");
        memoToggle.addActionListener(e -> updateModeLabels());
        modes.add(memoToggle);

        //選択モード切替
        multiSelectToggle = new JToggleButton("連続して選ぶ（複数選択）");
        multiSelectToggle.addActionListener(e -> {
            multiSelecting = multiSelectToggle.isSelected();
            grid.setMultiSelecting(multiSelecting);
        });
        modes.add(multiSelectToggle);

        //選択セルのメモの消去
        clearMemoBtn = new JButton("選択セルのメモ消去");
        clearMemoBtn.addActionListener(e -> clearNotesOnSelection());
        modes.add(clearMemoBtn);

        panel.add(modes);
        panel.add(Box.createVerticalStrut(10));

        //ゲーム操作
        JPanel ops = new JPanel(new java.awt.GridLayout(0,1,6,6));
        ops.setBorder(new javax.swing.border.TitledBorder("ゲーム操作"));

        //新しい盤面
        newGameBtn = new JButton("新しい盤面");
        newGameBtn.addActionListener(e -> newGame());
        ops.add(newGameBtn);

        //ヘルプ/使い方
        JButton helpBtn = new JButton("ヘルプ / 使い方");
        helpBtn.addActionListener(e -> showHelp());
        ops.add(helpBtn);

        panel.add(ops);
        panel.add(Box.createVerticalGlue());

        return panel;
    }

    /**
     * ゲームタイマーを開始/再開する
     */
    private void startGameTimer(){
        startEpochMillis = System.currentTimeMillis();                              //今の時刻を開始基準として記録
        //すでに動いているUIタイマーがあれば停止
        if (uiTimer!=null) {
            uiTimer.stop();
        }

        uiTimer = new javax.swing.Timer(500, e -> {                                 //SwingのTimerを生成
            long elapsed = (System.currentTimeMillis() - startEpochMillis)/1000L;   //開始からの経過秒
            scoreLabel.setText("経過: " + elapsed + " 秒");
        });

        uiTimer.start();                                                            //タイマー起動
    }

    /**
     * 現在の入力モードに応じて、ステータスラベルの説明文を更新する
     */
    private void updateModeLabels(){
        //メモモード
        if (memoToggle.isSelected()) {
            statusLabel.setText("メモモード: 1〜9でメモ追加/削除。複数選択ONで一括メモ可");
        //解答モード
        } else { 
            statusLabel.setText("解答モード: 1〜9で入力（ミス5回で終了 / 連続3回でヒント）");
        }
        applyModeVisuals();
    }

    /**
     * 主要な操作方法とルールをダイアログで表示する
     */
    private void showHelp(){
        String ls = System.lineSeparator();
        //操作方法・ルールのテキスト作成
        String msg = "■基本操作" + ls
                    + "・セルをクリックして選択→1〜9のボタンで確定入力" + ls
                    + "・メモモードON→1〜9でメモをトグル（同じ数字でON/OFF）" + ls
                    + "・『連続して選ぶ』ON→複数セルを選択→1〜9で複数メモを一括追加/削除" + ls + ls
                    + "■ルール" + ls
                    + "・ミス合計5回でゲームオーバー" + ls
                    + "・連続で3回ミスすると自動でヒントが1つ表示されます（正解セルが1つ埋まる）" + ls
                    + "・時間制限は無し。クリア時に経過秒数をスコアとして保存し、ランキングTOP10を表示します";
        JOptionPane.showMessageDialog(this, msg, "ヘルプ", JOptionPane.INFORMATION_MESSAGE);        //ダイアログで表示
    }

    /**
     * 盤面上に確定済みの数字dがいくつ置かれているかを数える
     * @param d 1~9
     * @return  配置数
     */
    private int countPlaced(int d){
        int cnt=0;
        Integer[][] u = board.user();
        //盤面からdがいくつあるかを数える
        for (int r=0;r<NumberPlaceBoard.SIZE;r++) {
            for (int c=0;c<NumberPlaceBoard.SIZE;c++) {
                Integer v = u[r][c];
                if (v!=null && v==d) {
                    cnt++;
                }
            }
        }

        //dの数を返す
        return cnt;
    }

    /**
     * 数字ボタンの有効/無効状態を更新する
     */
    private void refreshDigitButtons(){
        for (int i=0;i<9;i++){
            int d = i+1;
            boolean locked = countPlaced(d) >= 9;       //盤面上9個すべて確定済みならtrue
            boolean enabled = !locked && !isGameOver(); //ボタンを押せるのは数字が9個そろっていないかゲームオーバーでない場合のみ
            digitButtons[i].setEnabled(enabled);
            digitButtons[i].setToolTipText(locked ? "この数字は9個すべて確定済み" : null);
        }
    }

    /**
     * 数字ボタンが押されたときの動作を管理する
     * @param d 入力数字
     */
    private void onDigitPressed(int d){
        //ゲームオーバーなら何もしない
        if (isGameOver()) {
            return;
        }

        //メモモード
        if (memoToggle.isSelected()) {
            //複数選択モードなら選択されている各セルにdを入れる
            if (grid.isMultiSelecting() && !grid.getSelectedCells().isEmpty()) {
                for (Point p : grid.getSelectedCells()) {
                    board.toggleNote(p.x,p.y,d);
                }
                //選択解除
                grid.clearSelection();
            //単一選択モード
            } else {
                //単一セルが選ばれていることを要求
                Point sel = grid.getSingleSelection();
                if (sel == null) { 
                    beep("セルを選択してください"); 
                    return; 
                }
                board.toggleNote(sel.x, sel.y, d);
            }
        //解答モード
        } else {
            //単一セルが選ばれていることを要求
            Point sel = grid.getSingleSelection();
            if (sel == null) { 
                beep("セルを選択してください"); 
                return; 
            }
            //正解
            if (board.setUserIfCorrect(sel.x, sel.y, d)) {
                consecutiveMistakes = 0;
                updateStatusMistake();
            //不正解
            } else {
                totalMistakes++; consecutiveMistakes++;
                updateStatusMistake();
                //総ミス数がライフ以上になったらゲームオーバー
                if (totalMistakes >= MAX_MISTAKES) { 
                    gameOver(); 
                    return; 
                }
                //連続ミス数がヒントを表示させるための数以上になったらヒントを表示
                if (consecutiveMistakes >= CONSEC_HINT) { 
                    onProvideHint(); 
                    consecutiveMistakes = 0;
                    updateStatusMistake();
                }
            }
        }
        grid.refreshAll();      //盤面の再描画
        refreshDigitButtons();  //数字ボタンの有効/無効の更新
        checkClear();           //クリアチェック
    }

    /**
     * 選択セルのメモをクリアする。
     * 複数選択ONで複数セルが選ばれている場合は一括クリアする。
     */
    private void clearNotesOnSelection(){
        //複数選択モードかつ選択中のセルが空
        if (grid.isMultiSelecting() && !grid.getSelectedCells().isEmpty()) {
            //選択されている全セルのメモを削除
            for (Point p : grid.getSelectedCells()) {
                board.notes()[p.x][p.y].clear();
            }
        //単一選択モード
        } else {
            Point sel = grid.getSingleSelection();
            //単一セルが選ばれていることを要求
            if (sel == null) { 
                beep("セルを選択してください"); 
                return; 
            }
            board.notes()[sel.x][sel.y].clear();    //選択されているセルのメモを削除
        }

        grid.refreshAll();                          //画面更新
    }

    /**
     * ヒントとして未確定の1マスに正解を埋め、ダイアログで位置と数字を知らせる
     */
    private void onProvideHint(){
        java.awt.Point p = board.provideHint();     //pにヒントとして埋めたセルの座標を入れる

        //pがnullでないとき
        if (p != null) {
            grid.refreshAll();
            refreshDigitButtons();
            JOptionPane.showMessageDialog(this, String.format("ヒント: (%d,%d) に %d を入れました", p.x+1, p.y+1, board.solution()[p.x][p.y]));
        }
    }

    /**
     * 盤面が完全にクリアされたかを判定し、クリア時の処理を行う
     */
    private void checkClear(){
        //盤面が埋まってない場合は何もしない
        if (!board.isCleared()) {
            return;
        }

        //タイマーがnullでないならタイマーをストップさせる
        if (uiTimer!=null) {
            uiTimer.stop();
        }
        enableInputs(true);                                                     //入力系コントロールを有効にする
        long elapsed = (System.currentTimeMillis() - startEpochMillis)/1000L;   //プレイ開始からの経過秒を計算して確定スコアにする
        ScoreManager.ScoreRec current = scoreManager.append(elapsed);           //スコア管理に今回の秒数をCSVに追記する
        scoreManager.showRankingDialog(this, current);                          //TOP10までのダイアログを表示する
        statusLabel.setText("クリア！ スコア: " + elapsed + " 秒");              //ステータス表示をクリア・スコア表示にする
    }

    /**
     * ゲームオーバーかどうかを判定する
     * @return  true: 合計ミスが上限（5回）に達している
     */
    private boolean isGameOver(){ 
        return totalMistakes >= MAX_MISTAKES; 
    }

    /**
     * ゲームオーバー処理を行う
     */
    private void gameOver(){
        enableInputs(false);
        long elapsed = (System.currentTimeMillis() - startEpochMillis)/1000L;   //プレイ開始からの経過秒を計算して確定スコアにする
        //タイマーがnullでない時
        if (uiTimer!=null) {
            uiTimer.stop();                                                     //タイマーをストップ
            updateStatusMistake();                                              //ステータスラベルに現在のミス状態を更新
        }
        JOptionPane.showMessageDialog(this, "ゲームオーバー！経過: " + elapsed + " 秒", "終了", JOptionPane.WARNING_MESSAGE);
    }

    /**
     * 入力系ウィジェットの有効/無効を切り替える
     * @param on    trueで有効、falseで無効
     */
    private void enableInputs(boolean on){
        for (int i=0;i<9;i++) {
            int d = i+1;
            boolean locked = countPlaced(d) >= 9;       //盤面上に全てのdがある場合は無効にする
            digitButtons[i].setEnabled(on && !locked);  //onがtrueであり盤面に全てのdがない状態のときのみ有効
        }

        memoToggle.setEnabled(on);          //入力メモ切替ボタン有効
        multiSelectToggle.setEnabled(on);   //連続選択切替ボタン有効
        clearMemoBtn.setEnabled(on);        //選択セルのメモ消去ボタン有効
    }

    /**
     * ステータスラベルに現在のミス状況を表示する
     */
    private void updateStatusMistake(){ 
         mistakesLabel.setText("ミス: " + totalMistakes + "/" + MAX_MISTAKES + "（連続 " + consecutiveMistakes + "）");
    }

    /**
     * 盤面を作り直して新しいゲームを開始する
     */
    private void newGame(){
        int ans = JOptionPane.showConfirmDialog(this, "新しい盤面を作りますか？（現在の進行は失われます）", "確認", JOptionPane.YES_NO_OPTION);

        //「はい」を選択しない場合何もしない
        if (ans != JOptionPane.YES_OPTION) {
            return;
        }

        board = new NumberPlaceBoard(45);               //新しい問題（空き45）を作成
        getContentPane().remove(grid);              //画面から古いグリッドを取り外す
        grid = new GridPanel(board);                //新しいGridPanelに差し替え
        grid.setBorder(new CompoundBorder(new EmptyBorder(10,10,10,10), new LineBorder(Color.DARK_GRAY, 2)));
        add(grid, BorderLayout.CENTER);             //罫線を付けなおして中央に再配置
        revalidate();                               //レイアウト更新
        repaint();                                  //描画更新

        totalMistakes = consecutiveMistakes = 0;    //総ミス・連続ミスをリセット
        updateStatusMistake();                      //ミス状況ラベルを更新
        grid.clearHighlight();                      //数字ハイライトを解除
        startGameTimer();                           //経過時間カウントをゼロから再開
        refreshDigitButtons();                      //盤面初期状態に合わせて数字ボタンの有効/無効を更新
        enableInputs(true);                         //入力系コントロールを有効化
        statusLabel.setText("新しいゲームが始まりました");
    }

    /**
     * ビープ音を鳴らし、ステータスラベルにメッセージを表示する
     * @param msg   表示する短いガイダンス
     */
    private void beep(String msg){ 
        Toolkit.getDefaultToolkit().beep(); //ビープ音を鳴らす
        statusLabel.setText(msg);           //入力ラベルにメッセージを表示
    }

    /**
     * メモモードのON/OFFに合わせてUIを更新する
     */
    private void applyModeVisuals() {
        boolean memo = memoToggle.isSelected();

        // 盤面にモード反映（背景色とカーソル）
        grid.setMemoMode(memo);
        grid.applyCursor(new java.awt.Cursor(memo ? java.awt.Cursor.CROSSHAIR_CURSOR
                                                : java.awt.Cursor.DEFAULT_CURSOR));

        // ステータスバーの色
        statusLabel.setOpaque(true);
        statusLabel.setBackground(memo ? new java.awt.Color(240,255,240)
                                    : new java.awt.Color(240,245,255));

        // 数字ボタンの色味
        for (JButton b : digitButtons) {
            b.setOpaque(true);
            b.setBorder(new LineBorder(memo ? new java.awt.Color(120,190,120)
                                            : new java.awt.Color(100,150,200)));
            b.setBackground(memo ? new java.awt.Color(210,255,210)
                                : new java.awt.Color(210,235,255));
            b.setForeground(java.awt.Color.DARK_GRAY);
        }

        // トグルの見た目（任意・軽め）
        memoToggle.setOpaque(true);
        memoToggle.setBackground(memo ? new java.awt.Color(225,255,225)
                                    : new java.awt.Color(235,245,255));
    }
    
}