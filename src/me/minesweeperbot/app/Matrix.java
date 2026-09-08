package me.minesweeperbot.app;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class Matrix {
	
	/**
	 * {@link Map} where keys are a {@link List} of cells; values are the constraint.
	 */
	private Map<List<Integer>, Integer> equations;
	
	/**
	 * {@link Map} where keys are the cell position in row-major indexing; values are column position in matrix.
	 */
	private Map<Integer, Integer> varCol;
	
	private double[][] matrix;
	private int totalVars;
	private boolean matrixGenerated;
	
	Matrix() {
		this.equations = new HashMap<>();
		this.varCol = new HashMap<>();
		this.totalVars = 0;
		this.matrixGenerated = false;
	}
	
	/** 
	 * @param vars {@link List} of the cells in the constraint, whose position is in row-major indexing.
	 * @param val  The required number of mines in the constraint.
	 */
	public void insertEquation(List<Integer> vars, int val) {
		this.equations.put(List.copyOf(vars), val);
		for (int i = 0; i < vars.size(); i++) {
			if (!this.varCol.containsKey(vars.get(i))) {
				this.varCol.put(vars.get(i), totalVars);
				totalVars++;
			}
		}
		this.matrixGenerated = false;
	}
	
	/**
	 * @return {@link Map} where keys are a {@link List} of cells; values are the constraint.
	 */
	public Map<List<Integer>, Integer> getEquations() {
		if (!this.matrixGenerated)
			generateMatrix();

		return Map.copyOf(this.equations);
	}
	
	/** 
	 * @return {@link Map} where keys are the cell position in row-major indexing; values are column position in matrix.
	 */
	public Map<Integer, Integer> getKey() {
		return this.varCol;
	}
	
	public double[][] computeRREF() {
		if (!this.matrixGenerated)
			generateMatrix();
		
		int totRows = this.matrix.length;
		if (totRows == 0) 
			return this.matrix;
		int totCols = this.matrix[0].length;
		
		int row = 0;
		int col = 0;
		
		double[][] reducedMatrix = new double[totRows][totCols];
		
		for (int i = 0; i < totRows; i++) {
			reducedMatrix[i] = this.matrix[i].clone();
		}
		
		while (row < totRows && col < totCols) {
			
			// Choose correct row for pivot
			if (reducedMatrix[row][col] == 0) {
				int r = row + 1;
				while (r < totRows && reducedMatrix[r][col] == 0) {
					r++;
				}
				
				if (r == totRows) {
					col++;
					continue;
				}
				
				if (reducedMatrix[r][col] != 1) {
					double divisor = reducedMatrix[r][col];
					for (int i = 0; i < totCols; i++) {
						reducedMatrix[r][i] /= divisor;
					}
				}
				double[] temp = reducedMatrix[row];
				reducedMatrix[row] = reducedMatrix[r];
				reducedMatrix[r] = temp;
			}
			
			// Subtract current row from other rows to create pivot
			for (int i = 0; i < totRows; i++) {
				if (i == row) continue;
				
				double factor = -reducedMatrix[i][col] / reducedMatrix[row][col];
				
				for (int j = col; j < totCols; j++) {
					reducedMatrix[i][j] += reducedMatrix[row][j] * factor;
				}
			}
			
			row++;
			col++;
		}
		
		return reducedMatrix;
	}
	
	public void print() {
		if (!this.matrixGenerated) 
			generateMatrix();
		for (double[] row : this.matrix) {
			for (double i : row) {
				System.out.print((int) i + " ");
			}
			System.out.println();
		}
	}
	
	public void clear() {
		this.equations.clear();
		this.varCol.clear();
		this.totalVars = 0;
		this.matrixGenerated = false;
	}
	
	/**
	 *  Generates augmented matrix; a matrix in the form: [x1, x2, x3,...,xn], -> x1 + x2 + x3 = xn.
	 */
	private void generateMatrix() {
		if (this.matrixGenerated) 
			return;
		
		int rows = this.equations.size();
		int cols = totalVars + 1;

		if (rows == 0) {
			this.matrix = new double[0][0];
			return;
		}
		
		this.matrix = new double[rows][cols];
		
		int curRow = 0;
		
		for (var entry : this.equations.entrySet()) {
			List<Integer> variables = entry.getKey();
			Integer value = entry.getValue();
			
			Arrays.fill(this.matrix[curRow], 0.0);
			
			for (Integer var : variables) {
				this.matrix[curRow][varCol.get(var)] = 1.0;
			}
			
			this.matrix[curRow][cols - 1] = value;
			
			curRow++;
		}
		
		this.matrixGenerated = true;
	}
}