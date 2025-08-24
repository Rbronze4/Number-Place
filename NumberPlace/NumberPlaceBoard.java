import java.awt.Point;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * 盤面を管理するクラス
 * 
 * @author M.Murata, ChatGPT5
 */
public class NumberPlaceBoard {

    /** 行・列数 */
    public static final int SIZE = 9;

    /** １ブロックの行・列数 */
    public static final int SUB = 3;

    /** 完全解配列 */
    private final int[][] solution = new int[SIZE][SIZE];

    /** 問題配列 */
    private final int[][] puzzle = new int[SIZE][SIZE];

    /** 盤面 */
    private final Integer[][] user = new Integer[SIZE][SIZE];

    /*
     * SuppressWarnings アノテーションとは
     * →コンパイラに警告を抑制するよう指示するために使用する
     * 
     * 実体はHashSetの２次元配列を作り、変数はSet<Integer>の２次元配列を作るので警告が出る
     */
    /** メモ配列 */
    @SuppressWarnings("unchecked")
    /*
     * SetクラスはListと違い、重複する値を持つことができない
     * ジェネリクスの配列を作ることができない（実行時に型情報が消える）ので、HashSet[9][9]で妥協
     */
    private final Set<Integer>[][] notes = new HashSet[SIZE][SIZE];


    /**
     * ボードを生成するコンストラクタ
     * @param blanks 空きマス数
     */
    public NumberPlaceBoard(int blanks) {
        generateSolution(solution);                                 //完全解を生成
        makePuzzleFromSolution(solution, puzzle, blanks);           //問題を生成

        //
        for (int r=0;r<SIZE;r++) for (int c=0;c<SIZE;c++) {
            user[r][c] = (puzzle[r][c]==0) ? null : puzzle[r][c];   //問題配列に空がなければユーザ配列に代入する
            notes[r][c] = new HashSet<>();                          //各マスのメモ配列に整数の重複なし集合の空インスタンス生成
        }
    }

    /**
     * 完全解の配列を返す
     * @return  int[9][9]の配列
     */
    public int[][] solution() { 
        return solution; 
    }

    /**
     * 問題の配列を返す
     * @return  int[9][9]の配列
     */
    public int[][] puzzle() { 
        return puzzle; 
    }

    /**
     * 盤面を返す
     * @return  Integer[9][9]の配列
     */
    public Integer[][] user() { 
        return user; 
    }

    /**
     * 各マスのメモを返す
     * @return  Set<Integer>[9][9]の配列
     */
    public Set<Integer>[][] notes() { 
        return notes; 
    }

    /**
     * そのマスが問題として最初に埋まっているかどうかを返す
     * @param r 行
     * @param c 列
     * @return  true: 与えられた数字 / false: 空き
     */
    public boolean isGiven(int r,int c){ 
        return puzzle[r][c]!=0; 
    }

    /**
     * 指定マスにdを入力し、正解なら確定させる
     * @param r 行
     * @param c 列
     * @param d 入力値
     * @return  true: 正解で確定させた / false: 不正解・与えマスで入力不可
     */
    public boolean setUserIfCorrect(int r,int c,int d) {
        //問題として最初に埋まっているならfalseを返す
        if (isGiven(r,c)) {
            return false;
        }

        //完全解と一致しているならtrueを返す
        if (solution[r][c] == d) {
            user[r][c] = d;
            notes[r][c].clear();    //マス内のメモを削除
            removeNotesFor(r,c,d);  //縦・横・ブロック内のメモを削除
            return true;
        }

        //それ以外はfalseを返す
        return false;
    }

    /**
     * 指定マスのメモdをトグルする
     * @param r 行
     * @param c 列
     * @param d メモしたい数字
     */
    public void toggleNote(int r,int c,int d){
        //確定値が入っている場合は何もしない
        if (user[r][c]!=null) {
            return;
        }

        //指定マスに既にdが入っていればdを削除、入っていなければdを入力
        Set<Integer> s = notes[r][c];
        if (s.contains(d)) {
            s.remove(d);
        } else {
            s.add(d);
        }
    }

    /**
     * 正解dを確定させたときのメモの一括消去メソッド
     * @param r 行
     * @param c 列
     * @param d 確定した数字
     */
    public void removeNotesFor(int r,int c,int d){
        //横一列の該当するメモを削除
        for (int cc=0; cc<SIZE; cc++) {
            notes[r][cc].remove(d);
        }

        //縦一列の該当するメモを削除
        for (int rr=0; rr<SIZE; rr++) {
            notes[rr][c].remove(d);
        }

        //ブロック内のメモを削除
        int sr=(r/3)*3;
        int sc=(c/3)*3;
        for (int rr=sr; rr<sr+3; rr++) {
            for(int cc=sc; cc<sc+3; cc++) {
                notes[rr][cc].remove(d);
            }
        }
    }

    /**
     * ヒントとして未確定のランダム1マスに正解を埋める
     * @return  埋めたマスの座標 / すべて埋まっているならnull
     */
    public Point provideHint() {
        java.util.List<Point> empties = new ArrayList<>();  //リスト作成

        //確定値が入っていないマスをリストに入れる
        for (int r=0;r<SIZE;r++) {
            for (int c=0;c<SIZE;c++) {
                if (user[r][c]==null) {
                    empties.add(new Point(r,c));
                }
            }
        }

        //全てのマスが確定値である場合はnullを返す
        if (empties.isEmpty()) {
            return null;
        }

        //正解を埋める
        Collections.shuffle(empties);           //リスト内をシャッフル
        Point p = empties.get(0);
        user[p.x][p.y] = solution[p.x][p.y];
        notes[p.x][p.y].clear();
        return p;
    }

    /**
     * 盤面が正解で埋まっているかどうかを判定
     * @return  true: 全マスがsolutionと一致 / false: いずれかが未確定・不一致
     */
    public boolean isCleared() {
        //盤面のマスを確認する
        for (int r=0;r<SIZE;r++) {
            for (int c=0;c<SIZE;c++) {
                Integer v = user[r][c];
                //空白であるか完全解配列と等しくない場合はfalseを返す
                if (v==null || v!=solution[r][c]) {
                    return false;
                }
            }
        }

        //それ以外はtrueを返す
        return true;
    }

    /**
     * 与えられた9×9配列に完全解を生成する
     * @param out   出力先
     */
    private void generateSolution(int[][] out) {
        //二次元配列を0で埋める
        for (int[] row: out) {
            Arrays.fill(row, 0);
        }

        //完全解を作成する
        fill(out, 0, 0);
    }

    /**
     * 解を埋める内部関数
     * @param b 盤面
     * @param r 行
     * @param c 列
     * @return  true: 完成 / false: 戻って別分岐を探索
     */
    private boolean fill(int[][] b, int r, int c) {
        //すべて埋まっている場合はtrueを返す
        if (r == SIZE) {
            return true;
        }

        //次に進むマスを計算
        int nr = (c == SIZE-1) ? r+1 : r;
        int nc = (c + 1) % SIZE;

        //1~9の候補を作ってシャッフル
        java.util.List<Integer> nums = new ArrayList<>();
        for (int i=1;i<=9;i++) {
            nums.add(i);
        }
        Collections.shuffle(nums);

        //各候補vを試す
        for (int v : nums) {
            if (isValid(b, r, c, v)) {
                b[r][c] = v;
                if (fill(b, nr, nc)) {
                    return true;
                }
                b[r][c] = 0;
            }
        }

        //それ以外はfalseを返す
        return false;
    }

    /**
     * 値vが（r, c）に置けるかを判定する
     * @param b 盤面
     * @param r 行
     * @param c 列
     * @param v 1~9のいずれかの数値
     * @return  true: 同じ行・列・ブロックにvがない
     */
    private boolean isValid(int[][] b, int r, int c, int v) {
        //縦・横の判定
        for (int i=0;i<SIZE;i++) {
            if (b[r][i]==v || b[i][c]==v) {
                return false;
            }
        }

        //ブロック内の判定
        int sr = (r/SUB)*SUB;
        int sc = (c/SUB)*SUB;
        for (int i=0;i<SUB;i++) {
            for (int j=0;j<SUB;j++) {
                if (b[sr+i][sc+j]==v) {
                    return false;       //ブロック内にvがあればfalseを返す
                }
            }
        }

        //それ以外はtrueを返す
        return true;
    }

    /**
     * 完全解から問題を作成する
     * @param sol       完全解
     * @param out       出力先
     * @param blanks    目標の空き数
     */
    private void makePuzzleFromSolution(int[][] sol, int[][] out, int blanks) {
        //完全解から出力先の二次元配列へコピーする
        for (int r=0;r<SIZE;r++) {
            System.arraycopy(sol[r], 0, out[r], 0, SIZE);
        }

        //座標をリストに入れる
        java.util.List<Point> all = new ArrayList<>();
        for (int r=0;r<SIZE;r++) {
            for (int c=0;c<SIZE;c++) {
                all.add(new Point(r,c));
            }
        }

        //問題マスを決める
        Collections.shuffle(all);           //リスト内をシャッフル
        int removed=0;
        for (Point p: all) {
            if (removed>=blanks) {
                break;
            }
            int backup = out[p.x][p.y];     //出力先の二次元配列に入っている数字をbackupに入力する
            out[p.x][p.y] = 0;    
            if (!hasUniqueSolution(out)) {  
                out[p.x][p.y]=backup;       //一意性がなければ問題マスにしない
            } else {
                removed++;                  //一意性があればremovedを増やす
            }
        }
    }

    /**
     * パズルが一意解かを判定する
     * @param puzzle    空白の盤面
     * @return  true: 解が1つ / false: 0または2以上
     */
    private boolean hasUniqueSolution(int[][] puzzle) {
        //引数の二次元配列から用意した二次元配列にコピーする
        int[][] copy = new int[SIZE][SIZE];
        for (int r=0;r<SIZE;r++) {
            copy[r] = Arrays.copyOf(puzzle[r], SIZE);
        }

        //引数の二次元配列の一意性チェックを行う
        return countSolutions(copy, 2) == 1;
    }

    /**
     * 盤面の解の個数を数える
     * @param b     盤面
     * @param limit 打ち切り上限
     * @return      見つかった解の個数
     */
    private int countSolutions(int[][] b, int limit) {
        //最初の空白を調べる
        int[] pos = findEmpty(b);

        //空白がない場合は1を返す
        if (pos == null) {
            return 1;
        }

        int r = pos[0];
        int c = pos[1];
        int count = 0;
        //解の個数を数える
        for (int v=1; v<=9; v++) {
            if (isValid(b, r, c, v)) {
                b[r][c] = v;
                count += countSolutions(b, limit);
                if (count >= limit) {
                    b[r][c] = 0;
                    return count;
                }
                b[r][c] = 0;
            }
        }

        //見つかった解の個数を返す
        return count;
    }

    /**
     * 最初の空白マスを探す
     * @param b 盤面
     * @return  （r, c） / 空白がなければnull
     */
    private int[] findEmpty(int[][] b) {
        for (int r=0;r<SIZE;r++) {
            for (int c=0;c<SIZE;c++) {
                //マスが0である場合は行・列の配列を返す
                if (b[r][c]==0) {
                    return new int[]{r,c};
                }
            }
        }

        //それ以外はnullを返す
        return null;
    }

}