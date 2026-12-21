package test.beast.math.distributions;

import static org.junit.jupiter.api.Assertions.*;
import beast.base.spec.domain.PositiveReal;
import beast.base.spec.inference.parameter.RealVectorParam;
import beast.base.spec.type.RealVector;
import beastlabs.math.distributions.WeightedDirichlet;
import org.apache.commons.numbers.gamma.LogGamma;
import org.junit.jupiter.api.Test;

/**
 * require(gtools)
 * x <- rdirichlet(20, c(2,2,2) )
 * sprintf("%.15f", x[1,])
 * sprintf("%.15f",log(ddirichlet(x[1,], c(2,2,2) )))
 *
 * WeightedDirichlet param uses mean (sum / dim) = 1,
 * which is diff to Simplex whose values sum to 1.
 * @author Walter Xie
 */
public class WeightedDirichletTest  {

    /**
     * Dirichlet case, copied from DirichletTest.
     */
    @Test
    public void testLogPEqualWeights() {
        RealVectorParam<PositiveReal> weights = new RealVectorParam<>(new double[]{1.0,1.0,1.0,1.0,1.0}, PositiveReal.INSTANCE);
        double[] a = new double[]{1.0, 1.0, 1.0, 1.0, 1.0};
        RealVector<PositiveReal> alpha = new RealVectorParam<>(a, PositiveReal.INSTANCE);
        RealVectorParam<PositiveReal> p = new RealVectorParam<>(new double[]{0.2, 0.2, 0.2, 0.2, 0.2}, PositiveReal.INSTANCE);

        WeightedDirichlet wd = new WeightedDirichlet();
        // mean (sum / dim) = 0.2
        wd.initByName("param", p, "alpha", alpha, "weights", weights, "mean", 0.2);
        int n = alpha.size();
        double f0 = wd.calculateLogP();

        // Compute expected log density
        double sumAlpha = 0.0;
        for (int i = 0; i < n; i++) {
            sumAlpha += a[i];
        }

        double logGammaSumAlpha = LogGamma.value(sumAlpha);

        double sumLogGammaAlpha = 0.0;
        for (int i = 0; i < n; i++) {
            sumLogGammaAlpha += LogGamma.value(a[i]);
        }

        double sumLogX = 0.0;
        for (int i = 0; i < n; i++) {
            sumLogX += (a[i] - 1.0) * Math.log(p.get(i));
        }

        double exp = logGammaSumAlpha - sumLogGammaAlpha + sumLogX;

        assertEquals(exp, f0, 1e-6);
    }

    @Test
    public void testLogP() {
        RealVectorParam<PositiveReal> alpha = new RealVectorParam<>(new double[]{2.0,2.0,2.0}, PositiveReal.INSTANCE);
        RealVectorParam<PositiveReal> weights = new RealVectorParam<>(new double[]{100.0,150.0,250.0}, PositiveReal.INSTANCE);

        // mean (sum / dim) = 1
        RealVectorParam<PositiveReal> p1 = new RealVectorParam<>(new double[]{1.0,1.0,1.0}, PositiveReal.INSTANCE);
        WeightedDirichlet wd1 = new WeightedDirichlet(p1, alpha, weights);

        // 15 decimals
        // log Dirichlet(y | alpha) + sum_{i < dim - 1} log(w_i / (mean * sum w)), y_i = w_i x_i / sum_j w_j x_j
        assertEquals(-1.5324768712979715, wd1.calculateLogP(), 1e-10);

        RealVectorParam<PositiveReal> p2 = new RealVectorParam<>(new double[]{100.0,100.0,100.0}, PositiveReal.INSTANCE);
        WeightedDirichlet wd2 = new WeightedDirichlet();
        // mean (sum / dim) = 100
        wd2.initByName("param", p2, "alpha", alpha, "weights", weights, "mean", 100.0);

        assertEquals(-10.742817243274153, wd2.calculateLogP(), 1e-10);
    }

    /**
     * The density integrates to one over the hyperplane sum_i w_i x_i = mean * sum_i w_i,
     * with respect to Lebesgue measure on the first dim - 1 values (as for the Dirichlet).
     * Midpoint rule on the triangle of (x_0, x_1) with x_2 > 0.
     */
    @Test
    public void testNormalised() {
        double[] a = {2.0, 3.0, 4.0};
        double[] w = {1.5, 2.0, 3.0};
        double mean = 1.7;
        double total = mean * (w[0] + w[1] + w[2]);
        RealVectorParam<PositiveReal> alpha = new RealVectorParam<>(a, PositiveReal.INSTANCE);
        RealVectorParam<PositiveReal> weights = new RealVectorParam<>(w, PositiveReal.INSTANCE);
        RealVectorParam<PositiveReal> x = new RealVectorParam<>(new double[]{mean, mean, mean}, PositiveReal.INSTANCE);
        WeightedDirichlet wd = new WeightedDirichlet();
        wd.initByName("param", x, "alpha", alpha, "weights", weights, "mean", mean);

        int n = 600;
        double h0 = total / w[0] / n, h1 = total / w[1] / n;
        double mass = 0.0;
        for (int i = 0; i < n; i++) {
            double x0 = (i + 0.5) * h0;
            for (int j = 0; j < n; j++) {
                double x1 = (j + 0.5) * h1;
                double x2 = (total - w[0] * x0 - w[1] * x1) / w[2];
                if (x2 <= 0) continue;
                x.set(0, x0);
                x.set(1, x1);
                x.set(2, x2);
                mass += Math.exp(wd.calculateLogP()) * h0 * h1;
            }
        }
        assertEquals(1.0, mass, 1e-3);
    }
}
