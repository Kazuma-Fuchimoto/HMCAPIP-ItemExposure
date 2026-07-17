package logic;

import ilog.concert.IloException;
import ilog.concert.IloLinearNumExpr;
import ilog.concert.IloNumExpr;
import ilog.concert.IloNumVar;
import ilog.cplex.IloCplex;
import util.Item;

import java.util.ArrayList;
import java.util.BitSet;

//todo:整数計画法の目的変数を現在のクリーク内の出現数に変えたアプローチ
public class MinimumItemCreate {

/*
    public BitSet SolveImprove(ArrayList<BitSet> clique) {
        //this method make LP model file for CPLEX.
        //return the filename made.

        String times = GetFileName();
        BitSet result = null;

        try {
            IloCplex cplex = new IloCplex();

            this.itemBankSize = this.ItemDB.size();
            int constSize = this.Constraint.theta.size();

            IloNumVar[] numVars = new IloNumVar[this.itemBankSize];
            IloNumExpr[][] infoNumExprs = new IloNumExpr[constSize][this.itemBankSize];
            double[] randoms = new double[this.itemBankSize];

            for (int i = 0; i < itemBankSize; i++) {

                //テスト項目を取得
                Item item = this.ItemDB.get(i);

                //テスト項目の有無をバイナリ変数化
                numVars[i] = cplex.boolVar(item.id);

                //重み付けの値を修正：重み付けは出現数に変更
                //todo:1度も出現していないテストが目的変数に含まれないため＋１してる。
                randoms[i] = item.cnt + 1;

                //制約条件を保持
                for (int j = 0; j < constSize; j++) {
                    infoNumExprs[j][i] = cplex.prod(item.getInfo(this.Constraint.theta.get(j)), numVars[i]);
                }
            }

            System.out.print("cliqueSize" + clique.size());
            for (int p = 0; p < clique.size(); p++) {
                System.out.println(clique.get(p));
            }

            if (clique.size() != 0) {
                for (BitSet test : clique) {
                    IloNumVar[] itemVars = new IloNumVar[this.Constraint.NumOfItems.get(0)];
                    int idx = 0;

                    if (clique.size() == 12) {
                        System.out.print("");
                    }

                    for (int i = 0; i < test.length(); i++) {
                        if (test.get(i)) {
                            itemVars[idx] = numVars[i];
                            idx++;
                        }
                    }
                    //テスト毎に重複項目数の条件を追加する。
                    cplex.addEq(cplex.sum(itemVars), this.Constraint.UBofOverlappingItems.get(0));
                }
            }

            //todo:制約条件の追加（情報量の制約条件）
            //todo:制約条件の追加（重複項目数の制約条件）

            //目的関数のインスタンス
            IloLinearNumExpr objective = cplex.linearNumExpr();

            //目的関数を修正：重み付けを出現数に変更
            objective.addTerms(randoms, numVars);

            //目的関数の条件を変更：出現数の最小化問題に修正（テスト）
            cplex.addMinimize(objective);

            //制約条件：テスト項目数
            //todo:テスト数が定数になっている。
            cplex.addEq(cplex.sum(numVars), this.Constraint.NumOfItems.get(0));

            //制約条件：テスト情報量
            for (int k = 0; k < constSize; k++) {
                //cplex.addGe(cplex.sum(infoNumExprs[k]), this.Constraint.InformationLB.get(k));
                //cplex.addLe(cplex.sum(infoNumExprs[k]), this.Constraint.InformationUB.get(k));
                cplex.addRange(this.Constraint.InformationLB.get(k), cplex.sum(infoNumExprs[k]), this.Constraint.InformationUB.get(k));
            }

            if (this.debug) {
                //Debug時はlpファイルを出力
                cplex.exportModel(this.LPPATH + times + ".java.lp");
            }

            if (cplex.solve()) {
                if (this.debug) {
                    System.out.println(cplex.getStatus());
                }

                result = new BitSet();

                double[] solution = cplex.getValues(numVars);

                String tmp = "";
                for (int l = 0; l < solution.length; l++) {
                    if (l < itemBankSize) {
                        if (solution[l] > 0.9) {
                            result.set(l);
                            tmp = tmp + ItemDB.get(l).id.substring(5) + ",";

                            //ItemBankの出現数を加算
                            this.ItemDB.get(l).cnt++;

                        } else if (solution[l] < 0.1) {
                            result.clear(l);
                        }
                    } else {
                        tmp = tmp + solution[l] + ",";
                    }
                }
            }

            //cplexをclose
            cplex.end();

            return result;
        } catch (IloException exc) {
            System.err.println("Concert exception caught: " + exc);
            return null;
        }

    }
*/

}
