package logic;

import ilog.concert.IloException;
import ilog.concert.IloNumVar;
import ilog.cp.IloCP;
import ilog.cplex.IloCplex;
import util.Constraint;
import util.Item;
import util.UtiltyFunction;

import java.io.IOException;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Random;
import java.util.concurrent.Callable;
import java.io.FileOutputStream;
import java.io.PrintStream;

public class LpSearch implements Callable<IPResultModel> {
    private String PATH = ".//";
    private String LPPATH = PATH + "lp//";
    private String LOG_PATH = PATH + "log//";

    private boolean debug = true;

    public int itemBankSize;
    private ArrayList<Item> ItemDB = new ArrayList<>();
    private ArrayList<BitSet> Clique;
    private ArrayList<BitSet> Result;

    public IloCplex Cplex;

    public void setConstraint(Constraint con, ArrayList<BitSet> clique) {
        this.Constraint = con;
        this.ItemDB = Constraint.getItemBank();
        this.Clique = clique;
    }

    private Random RANDOM = new Random();
    private Constraint Constraint = null;

    public IloNumVar[] NumVars;
    public int threadNum;

    long start;

    /**
     *
     * @return 探索解の@code ArrayList<BitSet>
     */
    public IPResultModel call() {
        return this.Solve();
    }

    /**
     * 整数計画法を用いて、実行可能テストをリスト形式で返却
     */
    public IPResultModel Solve() {

        try {
            IPResultModel model = new IPResultModel();
            ArrayList<BitSet> result = new ArrayList<>();

            //コールバッククラスの初期化
            //LpSearch.LogCallback log = new LpSearch.LogCallback(this.NumVars, itemBankSize);

            //コールバッククラスをcplexに設定
            //this.Cplex.use(log);

            //Parameterの指定は個別インスタンスで行う。
            //this.Cplex.setParam(IloCplex.Param.MIP.Pool.Replace, 2);

            //Cplexのログ出力を最小限にとどめておく。
            this.Cplex.setParam(IloCplex.Param.MIP.Display, 0);

            this.Cplex.setParam(IloCplex.Param.Threads, this.threadNum);

            this.Cplex.setParam(IloCplex.Param.TimeLimit, 60);

            //FileOutputStream fos = new FileOutputStream("cplex.log");
            //PrintStream ps = new PrintStream(fos);

            //this.Cplex.setOut(fos);
            //this.Cplex.setOut(System.out);

            long st = System.currentTimeMillis();

            //this.Cplex.exportModel("bigM.Lp");
            //探索開始
            if (this.Cplex.solve()) {
                //計算時間を記録
                model.ct = System.currentTimeMillis() - st;

                //探索途中の解を結果セットに保存
                result = new ArrayList<>();
                //result.addAll(log.result);

                //最適解を結果セットに追加
                result.add(UtiltyFunction.ConvertSolutionToBitSet(this.Cplex.getValues(this.NumVars), this.itemBankSize));
                model.results = result;

                //探索したノード数をセット
                model.nodes = this.Cplex.getNnodes64();

                // Enum for cut types
                int[] cutTypes = {
                        IloCplex.CutType.Cover,
                        IloCplex.CutType.FlowCover, IloCplex.CutType.GUBCover, IloCplex.CutType.ImplBd,
                        IloCplex.CutType.MIR, IloCplex.CutType.ZeroHalf,
                        IloCplex.CutType.LiftProj, IloCplex.CutType.LocalCover, IloCplex.CutType.Tighten,
                        IloCplex.CutType.ObjDisj
                };
                int sumCuts = 0;
                for (int cutType : cutTypes) {
                    int numCuts = this.Cplex.getNcuts(cutType);
                    if (numCuts > 0) {
                        sumCuts += numCuts;
                    }
                }
                //切除平面数（カット数）をセット
                model.cuts = sumCuts;


            } else {
                System.out.println("解が見つかりませんでした。");
            }

            //cplexをclose
            this.Cplex.end();

            return model;
        } catch (IloException exc) {
            System.err.println("Concert exception caught: " + exc);
            return null;
        }
        //catch (IOException e) {
        //    System.out.println("IOException caught: " + e);
        //    return null;
        //}
    }

    /**
     * cplexが解を生成した時にCallBackされるクラス
     */
    public class LogCallback extends IloCplex.MIPInfoCallback {
        private IloNumVar[] _var;
        private double _currentIncumbent;
        private int _itemBankSize;

        /** 探索途中の解を保持 */
        public ArrayList<BitSet> result;

        LogCallback(IloNumVar[] var, int itemBankSize) {
            _var = var;
            _currentIncumbent = 0;
            _itemBankSize = itemBankSize;
            result = new ArrayList<>();
        }

        /**
         * CallBack時に最初に呼ばれるメソッド
         * @throws IloException:cplex例外エラー
         */
        public void main() throws IloException {
            //解を持つか調査
            if (hasIncumbent()) {
                //現時点での最適値と値が異なる場合のみ解を保存する。
                if (_currentIncumbent != getIncumbentObjValue()) {
                    //解を取得
                    double[] sol = getIncumbentValues(this._var);

                    //解をBitSetに変換して保存
                    this.result.add(UtiltyFunction.ConvertSolutionToBitSet(sol, _itemBankSize));
                }
                //現在の最適値を保存
                this._currentIncumbent = getIncumbentObjValue();
            }
        }
    }


}
