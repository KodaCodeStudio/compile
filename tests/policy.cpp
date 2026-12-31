#include "route.hpp"
#include <cstdlib>
#include <iostream>
using namespace routing;
#define CHECK(x) do { if (!(x)) { std::cerr << "Failed line " << __LINE__ << '\n'; return EXIT_FAILURE; } } while(false)
int main() {
    std::vector<Pin> pins{{1,Kind::InternalMic,true,true,0},{2,Kind::JackMic,true,true,3},
                          {3,Kind::Speaker,true,true,0},{4,Kind::JackPlayback,true,true,3}};
    std::vector<Switch> controls{{11,false,4,{3,4}},{12,true,1,{1,2}}};
    auto plan=decide(pins,controls);
    CHECK(plan && plan->changes.size()==2 && plan->changes[0].input);
    CHECK(!decide(pins,{}));
    CHECK(decide(pins,{controls[0]})->changes.size()==1);
    auto bad=pins;
    bad[1].connected=false; CHECK(!decide(bad,controls));
    bad=pins; bad[2].active=false; CHECK(!decide(bad,controls));
    bad=pins; bad[3].location=5; CHECK(!decide(bad,controls));
    bad=pins; bad.push_back(pins[1]); CHECK(!decide(bad,controls));
    auto wrong=controls; wrong[0].links.push_back(9); CHECK(!decide(pins,wrong));
    wrong=controls; wrong[0].selected=8; CHECK(!decide(pins,wrong));
    wrong=controls; wrong[0].selected=3; wrong[1].selected=2;
    CHECK(decide(pins,wrong)->changes.empty());
    std::vector<Change> owned;
    Id in=1,out=4;
    auto read=[&](Change c)->std::optional<Id>{return c.input?in:out;};
    auto write=[&](Change c,Id id){(c.input?in:out)=id;return true;};
    CHECK(apply(*plan,owned,read,write)); CHECK(in==2 && out==3);
    CHECK(!apply(*plan,owned,read,write));
    CHECK(!restore(owned,read,[](Change,Id){return false;}));
    out=99;
    CHECK(restore(owned,read,write)); CHECK(in==1 && out==99);
    out=4;
    CHECK(!apply(*plan,owned,read,[&](Change c,Id id){return c.input && write(c,id);}));
    CHECK(in==1 && out==4 && owned.empty());
    CHECK(!apply(*plan,owned,read,[](Change,Id){return true;}));
    CHECK(owned.empty());
    std::cout << "Routing policy checks passed\n";
}
