package basis;

import logic.RndMCP;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.BitSet;

import util.FileOpen;
import util.UtiltyFunction;
import util.score.ExposureCounter;

public abstract class BaseTestHybridRBPGenerator extends BaseTestGenerator {
    //RndMCPで1度の探索にしようする部分グラフのノード数
    protected int _C1;
    //RndMCPで1度の最大クリーク探索にかける時間
    protected double _C2;
    //RndMCPの探索に利用する実行時間
    protected double _timeOver;
    //探索中のクリークを保持
    protected ArrayList<BitSet> CurrentClique;
    //初期探索を予め実行している場合はTrue
    //同時にテストを行う場合などに初期探索解を合わせておくため、持っているプロパティ
    public boolean AlreadyInitSearch;
    //Lpの解のうち、追加した頂点の個数
    public int LpTotalVertices = 0;
    //Lpの解の総数
    public int LpTotalSolutions = 0;

    //RndMCPの結果を保存するフォルダ名
    private final String _tempFolderName = ".//TempData//";
    //RndMCPの結果を保存するファイルの基底名
    private final String _tempFileBaseName = "TempSave.csv";

    private String PATH = ".//";
    private String LOG_PATH = PATH + "log//";

    public int ParallelNum = 1;
    public int subGraphSize = 1;
    public boolean ipLbInit = false;

    //RndMCPの実行条件を設定
    public void SetRndMCPConstrain(int c1, double c2, double timeOver) {
        this._C1 = c1;
        this._C2 = c2;
        this._timeOver = timeOver;
    }

    protected void InitialSearch() {
        //初期探索解が既に設定されている場合は初期探索を行わない。
        if (this.AlreadyInitSearch) {
            return;
        }

        //RndMCPで初期解を探索
        RndMCP rnd = new RndMCP();
        rnd.C1 = this._C1;
        rnd.C2 = this._C2;
        rnd.timeOver = this._timeOver;
        rnd.SetConstraint(super.constraint);
        rnd.Generate();

        //結果が得られた場合は流用出来るようにCSV出力する。
        if (rnd.result != null && 0 < rnd.result.size()) {
            //探索結果の最大クリークを初期解に設定
            this.CurrentClique = rnd.result;
            //探索結果の最大クリークを初期解に設定
            super.result = (ArrayList<BitSet>) this.CurrentClique.clone();
            //探索結果を最大クリークとして出力
            this.OutputTempTests();
            //Consoleにも出力
            System.out.println("InitializeResult" + rnd.result.size());
            System.out.println("Random");
        } else {
            //探索解が存在しない場合は空集合を設定
            this.CurrentClique = new ArrayList<>();
            super.result = (ArrayList<BitSet>) this.CurrentClique.clone();
        }
    }

    public void Generate() {
        //基底クラスのGenerateを呼び出し
        super.Generate();
    }

    /**
     * 前処理
     * 生成済の初期解が存在する場合は読み込む
     */
    public void PrePreprocess() {
        //初期探索解を持つ
        //todo:外側から設定出来るようにする。
        this.AlreadyInitSearch = true;
        if (this.AlreadyInitSearch) {
            //外部ファイルから初期解のテストを読み込み
            this.ReadTests("");
            //初期解を読み込む場合はRndMCPの探索時間を差し引いてログ出力
            this.ExportCsv(0, 0, 0, System.currentTimeMillis() - ((long)this._timeOver));
        } else {
            //初期解を読み込まない場合は現在時刻をログ出力
            this.ExportCsv(0, 0 , 0, System.currentTimeMillis());
        }
        //共通チェック処理
        if (!super.InitializeCheck()) {
            return;
        }
    }

    public void ReadTests(String high) {

        String fileName = ".//TempData//" + "i" + high + "_" + this.constraint.getItemBank().size() + "_" + this.constraint.NumOfItems.get(0) + "_" + this.constraint.UBofOverlappingItems.get(0) + "" + ".csv";

        //file形式が新しくなっている注意.
        String[][] data = FileOpen.loadDataString(fileName);

        ArrayList<BitSet> tests = new ArrayList<>();

        for (int j = 0; j < data.length; j++) {
            int k = 0;
            BitSet test = new BitSet();
            for (int i = 0; i < data[j].length; i++) {
                do {
                    if (data[j][i].equals(this.constraint.getItemBank().get(k).id)) {
                        test.set(k);
                        k++;
                        break;
                    } else {
                        test.clear(k);
                        k++;
                    }
                } while(true);
            }
            tests.add(test);


            if (j % 1000 == 0) {
                System.out.println();
            } else if (j % 100 == 0) {
                System.out.print("|");
            }
        }

        //探索中のCliqueに読み込んだテストを設定
        this.CurrentClique = (ArrayList<BitSet>) tests.clone();
        this.result = (ArrayList<BitSet>) tests.clone();
    }

    public void OutputTempTests() {

        String FileFullPath = _tempFolderName + super.constraint.getItemBank().size() + "_" +
                super.constraint.NumOfItems.get(0) + "_" + super.constraint.UBofOverlappingItems.get(0) + _tempFileBaseName;
        PrintWriter pt = null;
        try {
            pt = new PrintWriter(FileFullPath);
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }

        for (BitSet test : this.CurrentClique) {
            for (int i = 0; i < test.size(); i++) {
                if (i != 0) {
                    pt.print(",");
                }
                //false:0, true:1
                pt.print(Boolean.TRUE.compareTo(test.get(i)));
            }
            pt.println();
        }
        pt.close();
    }

    public void ExportCsv(int solveSize, int cliqueSize, int currentSize, long timeMillis) {

        try {
            String fileName = LOG_PATH + super.method.name() + "_Bank" + super.constraint.getItemBank().size() + "_Len" +
                    super.constraint.NumOfItems.get(0) + "_OC" + super.constraint.UBofOverlappingItems.get(0) + "_" +
                    "_SubSize" + String.valueOf(this.subGraphSize) + "_LB" + String.valueOf(this.ipLbInit) +
                    "ParallelNumber" + "_" + String.valueOf(this.ParallelNum) + "_" + "SearchLog.csv";

            // 出力ファイルの作成
            FileWriter f = new FileWriter(fileName, true);
            PrintWriter p = new PrintWriter(new BufferedWriter(f));

            // 内容をセットする。
            p.print(solveSize);
            p.print(",");
            p.print(cliqueSize);
            p.print(",");
            p.print(currentSize + cliqueSize);
            p.print(",");
            if (super.result != null) {
                if (currentSize + cliqueSize < super.result.size()) {
                    p.print(super.result.size());
                } else {
                    p.print(currentSize + cliqueSize);
                }
            } else {
                p.print(0);
            }
            p.print(",");
            p.print(timeMillis);
            p.println();

            // ファイルに書き出し閉じる
            p.close();

            System.out.println("ファイル出力完了！");

        } catch (Exception ex) {
            ex.printStackTrace();
        }

    }

    public void ExportLstCsv(int pn) {

        try {
            String fileName = LOG_PATH + super.method.name() + "_Bank" + super.constraint.getItemBank().size() +
                    "_Len" + super.constraint.NumOfItems.get(0) + "_OC" + super.constraint.UBofOverlappingItems.get(0) +
                    "_SubSize" + String.valueOf(this.subGraphSize) + "_LB" + String.valueOf(this.ipLbInit) +
                    "_Parallel" + String.valueOf(this.ParallelNum) + "SearchLogFinal.csv";

            // 出力ファイルの作成
            FileWriter f = new FileWriter(fileName, true);
            PrintWriter p = new PrintWriter(new BufferedWriter(f));

            // 内容をセットする。
            p.print(pn);
            p.print(",");
            p.print(this.LpTotalSolutions);
            p.print(",");
            p.print(this.LpTotalVertices);
            p.print(",");
            p.print(System.currentTimeMillis());
            p.println();

            // ファイルに書き出し閉じる
            p.close();

            System.out.println("ファイル出力完了！");

        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public void OutputResult(String FileName) {

        //todo:テスト条件毎にフォルダ構成を分けたい。

        String FileFullPath = this.OUTPUT_FILE_PATH + UtiltyFunction.GetFileName() + method + "_" + FileName;
        PrintWriter pt = null;
        try {
            pt = new PrintWriter(FileFullPath);
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }
        pt.println("版構成条件概要");
        pt.println("アイテムバンクサイズ," + this.constraint.getItemBank().size());

        pt.println("分野,出題数,重複項目数,サブグラフサイズ,初期値,並列化数");

        for (int i = 0; i < this.constraint.Fields.size(); i++) {
            pt.println(this.constraint.Fields.get(i) + "," + this.constraint.NumOfItems.get(i) + "," +
                            this.constraint.UBofOverlappingItems.get(i) + "," + String.valueOf(this.subGraphSize) + "," +
                            String.valueOf(this.ipLbInit) + "," + String.valueOf(this.ParallelNum));
        }
        pt.println("theta,LB of I(theta), UB of I(theta)");
        for (int iii = 0; iii < this.constraint.theta.size(); iii++) {
            pt.print(this.constraint.theta.get(iii) + ",");
            pt.print(this.constraint.InformationUB.get(iii) + ",");
            pt.println(this.constraint.InformationLB.get(iii));
        }


        ExposureCounter e = new ExposureCounter();
        e.SetData(this.constraint.getItemBank());
        pt.println("構成テスト数," + this.result.size());
        pt.println("露出度," + e.Score(this.result));

        pt.println("以下構成テスト");
        pt.println("-----");
        IDGen();
        for (int i = 0; i < this.result.size(); i++) {
            //System.out.println(this.result.get(i));
            pt.println(this.resultIds.get(i));
        }
        pt.println("-----");

        pt.close();

    }
}
