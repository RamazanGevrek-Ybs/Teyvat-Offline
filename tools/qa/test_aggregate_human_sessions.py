#!/usr/bin/env python3
"""Synthetic in-memory tests; no game, no file writes."""
from aggregate_human_sessions import scene_sequences, ids, pairs
import copy
import unittest

def event(seq, kind, a=0, b=0, c=0):
    return dict(seq=seq,kind=kind,a=a,b=b,c=c,scene=3,load=0,
                time=f"2026-01-01T00:00:{seq:02d}.000Z")

def full():
    return [event(1,"scene_begin"),event(2,"packet_in",4492),
            event(3,"packet_out",4095),event(4,"packet_in",29835),
            event(5,"packet_out",26449),event(6,"scene_native_wire",0,77,999),
            event(7,"packet_in",4107),event(8,"packet_out",8167),
            event(9,"scene_native_wire",1,77,444),event(10,"packet_in",21559),
            event(11,"packet_out",2159),event(12,"scene_native_wire",2,77,-3),
            event(13,"scene_native_post")]

class Contract(unittest.TestCase):
    def test_complete(self):
        result=scene_sequences(full())
        self.assertEqual(result["full_ordered_epochs"],1)
        self.assertEqual(result["begin_to_post_s"]["median"],12.0)
        self.assertNotIn("77",str(result))
        self.assertNotIn("999",str(result))
    def test_incomplete(self):
        self.assertEqual(scene_sequences(full()[:-1])["full_ordered_epochs"],0)
    def test_wrong_phase_order(self):
        data=full();data[5]["a"],data[8]["a"]=1,0
        self.assertEqual(scene_sequences(data)["full_ordered_epochs"],0)
    def test_mixed_epoch(self):
        data=full();data[8]["b"]=78
        self.assertEqual(scene_sequences(data)["full_ordered_epochs"],0)
    def test_zero_wire(self):
        data=full();data[8]["c"]=0
        self.assertEqual(scene_sequences(data)["full_ordered_epochs"],0)
    def test_missing_packet(self):
        self.assertEqual(scene_sequences([x for x in full() if x["seq"]!=5])["full_ordered_epochs"],0)
    def test_gap_and_duplicate(self):
        data=full();data[5]["seq"]=4
        result=scene_sequences(data)
        self.assertEqual(result["duplicate_sequence"],1)
        self.assertEqual(result["sequence_gaps"],1)
    def test_duplicate_request_not_duplicate_epoch(self):
        data=full()
        data.insert(7,event(14,"packet_in",4107))
        self.assertEqual(scene_sequences(data)["full_ordered_epochs"],1)
    def test_distinct_quest_count(self):
        data=[dict(kind="quest_finish",main=1,sub=10),
              dict(kind="quest_finish",main=1,sub=10),
              dict(kind="quest_finish",main=1,sub=11),
              dict(kind="quest_start",main=2,sub=12)]
        self.assertEqual(ids(data,"quest_finish"),[10,11])
        self.assertEqual(len(pairs(data,"quest_finish")),2)

if __name__=="__main__":
    unittest.main()
