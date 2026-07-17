package logic;

import java.util.ArrayList;
import java.util.BitSet;

import util.graph.GraphStructure;

public class MaxCliqueMCT {
    public ArrayList<BitSet> Clique;
    public ArrayList<BitSet> MaxClique;
    public double dens;

    public void solve(GraphStructure graph) {
        final double _th1 = 0.4;
        final double _th2 = 0.1;

        //todo:dens < 0.1の時はMCSに切り替える。
        if (dens < 0.1) {
            //MCSMethod
        }

        //todo:MCTは0.1 < densの時に実施

        //todo:拡張イニシャルソート

        //todo:グラフデータの再構成

        //初期解の候補としてk-opt LocalSearchを実行
        ArrayList<BitSet> koptClique = this.KOptLocalSearch(graph);

        //todo:拡張イニシャルソートとk-optで得られた極大クリークの内、大きい方を初期解に設定



    }

    public ArrayList<BitSet> KOptLocalSearch(GraphStructure graph) {


        return new ArrayList<BitSet>();
    }
}
