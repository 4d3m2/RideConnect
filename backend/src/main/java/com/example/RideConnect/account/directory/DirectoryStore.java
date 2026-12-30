package com.example.RideConnect.account.directory;

import java.util.List;

interface DirectoryStore {
  long count();

  List<AccountDirectory.Entry> read(DirectoryQuery query);
}
