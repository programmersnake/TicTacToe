package com.dkostin.tictactoe.ai;

import com.dkostin.tictactoe.model.Board;
import com.dkostin.tictactoe.model.CellPos;
import com.dkostin.tictactoe.model.Difficulty;
import com.dkostin.tictactoe.model.Mark;

/**
 * Strategy interface for selecting an AI move on a board.
 */
public interface AiMoveSelector {

    CellPos chooseMove(Board board, Mark aiMark, Difficulty difficulty);
}
