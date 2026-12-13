package com.nttdata.bootcamp.account.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Datos modificables de una cuenta: titulares y firmantes. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountUpdateRequest {

  private List<String> holders;
  private List<String> signers;
}
